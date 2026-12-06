/*
 * Copyright 2026 OpenXpeng
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xiaopeng.xposed.speed.volume.module.service.commons

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.concurrent.CopyOnWriteArrayList

/**
 * [MutableState] 的线程安全实现，可在任意线程读写：
 * Hook 回调、EventBus 线程、主线程都可以直接 `state.value = x`，无需额外切换线程。
 *
 * 派发规则：
 * 1. **值不变不派发**：新值与当前值相等时直接返回，高频重复写入不会产生回调；
 * 2. **不重排**：每次写入递增版本号，订阅者按版本号只接受更新的一条，
 *    并发写入时回调看到的值只会单调前进，不会出现「先收到新值、再收到旧值」；
 * 3. **合并派发**：派发期间到达的多次写入会被收敛成一次回调（取最新值），
 *    与 `StateFlow` 的合并语义一致，避免慢订阅者被高频车速事件淹没；
 * 4. **回调不在锁内**：锁只保护「比较 + 赋值 + 版本递增」，回调在锁外执行，
 *    订阅者内部再读写其它状态不会死锁。
 */
internal class ImplMutableState<T>(initialValue: T) : MutableState<T> {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    /** 订阅者按注册顺序派发；写时复制让派发期间的遍历无需加锁。 */
    private val mObservers = CopyOnWriteArrayList<Subscription>()

    /** 保护 [mValue]、[mVersion] 与 [mDispatching] 的一致性，同时用于 [update] 的「读 - 改 - 写」。 */
    private val mLock = Any()

    /** 当前值；读路径不加锁，因此必须 volatile。 */
    @Volatile
    private var mValue: T = initialValue

    /** 单调递增的写入版本，仅用于丢掉迟到的旧值，由 [mLock] 保护。 */
    private var mVersion: Long = 0L

    /** 是否已有线程在派发；期间的新写入只更新值，由派发线程收敛。由 [mLock] 保护。 */
    private var mDispatching = false

    override var value: T
        get() = mValue
        set(value) = setValueDirect(value)

    override fun subscribe(observer: StateObserver<T>): StateSubscription {
        val subscription = Subscription(observer)
        val initialValue: T
        val initialVersion: Long
        synchronized(mLock) {
            mObservers.add(subscription)
            initialValue = mValue
            initialVersion = mVersion
        }

        // 注册即回调当前值，调用方不必再自行读一次；若派发线程已抢先投递了更新的值，
        // 下面这条旧版本会被 Subscription 的版本判断丢掉
        subscription.dispatch(initialValue, initialVersion)
        return StateSubscription { mObservers.remove(subscription) }
    }

    override fun update(transform: (T) -> T): T {
        val newValue: T
        val toNotify: Boolean
        synchronized(mLock) {
            // 在锁内取值、计算并写回，避免两个调用方基于同一个旧值各算一次
            newValue = transform(mValue)
            if (newValue == mValue) {
                return mValue
            }
            mValue = newValue
            mVersion++
            toNotify = !mDispatching
            mDispatching = true
        }

        // 派发必须在锁外进行，否则订阅者在回调里再调 update 会死锁
        if (toNotify) {
            drain()
        }
        return newValue
    }

    private fun setValueDirect(newValue: T) {
        synchronized(mLock) {
            if (mValue == newValue) {
                return
            }
            mValue = newValue
            mVersion++
            if (mDispatching) {
                // 已有派发线程，它会在下一轮读到最新值，这里只登记不派发
                return
            }
            mDispatching = true
        }

        drain()
    }

    /**
     * 反复取最新值派发，直到没有新写入为止；期间合并的中间值不再逐个回调。
     *
     * 「派发权」在退出前一体释放：若在判定 [mVersion] 稳定之后才释放，
     * 中间到达的写入会看到 [mDispatching] 已复位却没人派发，导致该值永久丢失。
     */
    private fun drain() {
        try {
            while (true) {
                val snapshot: T
                val version: Long
                synchronized(mLock) {
                    snapshot = mValue
                    version = mVersion
                }

                for (subscription in mObservers) {
                    subscription.dispatch(snapshot, version)
                }

                synchronized(mLock) {
                    if (mVersion == version) {
                        mDispatching = false
                        return
                    }
                    // 否则说明派发期间又有写入，继续下一轮，派发权不释放
                }
            }
        } finally {
            // 兜底：即使派发过程中抛出 Throwable，也要释放派发权，否则后续写入将永远不再通知
            synchronized(mLock) {
                mDispatching = false
            }
        }
    }

    /**
     * 单次订阅：按版本号去重，保证同一个值只回调一次，也不会用旧值覆盖已投递的新值。
     *
     * 单个订阅者抛异常只记录日志，不打断其它订阅者。
     */
    private inner class Subscription(private val mObserver: StateObserver<T>) {

        private var mDispatchedVersion: Long = NO_VERSION

        fun dispatch(value: T, version: Long) {
            if (version <= mDispatchedVersion) {
                return
            }
            mDispatchedVersion = version
            try {
                mObserver.onChanged(value)
            } catch (t: Throwable) {
                mLogger.error("ImplMutableState:observer threw value={}", value, t)
            }
        }

    }

    private companion object {

        /** 尚未投递过任何版本；版本从 0 开始递增，故取 -1。 */
        private const val NO_VERSION = -1L

    }

}
