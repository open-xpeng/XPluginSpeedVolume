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

/**
 * 只读状态容器，语义与 Compose 的 `State` 一致：
 * [value] 永远是「此刻」的最新值，读取它不需要订阅、也不会阻塞。
 *
 * 下游只依赖本接口即可拿到值，写入能力留在 [MutableState]，避免状态被任意修改。
 */
interface State<out T> {
    val value: T
}

/**
 * 状态变化的订阅回调。
 *
 * 回调在「触发变更的那个线程」上同步执行，与 Compose 的 `collectAsState` 不同，不做线程切换：
 * 写入方在哪个线程，回调就在哪个线程。需要切线程时请自行投递到 `Handler`/`Schedulers`。
 *
 * 回调必须短小非阻塞；抛出的异常会被 [MutableState] 捕获并记录日志，不会影响其他订阅者。
 */
fun interface StateObserver<in T> {
    fun onChanged(value: T)
}

/**
 * [MutableState.subscribe] 的返回值，用于取消订阅。
 *
 * 重复调用 [dispose] 无副作用；实现 [AutoCloseable] 以便用 `use { }` 自动取消。
 */
fun interface StateSubscription : AutoCloseable {
    fun dispose()

    override fun close() = dispose()
}
