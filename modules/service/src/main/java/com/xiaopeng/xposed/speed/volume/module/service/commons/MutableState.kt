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
 * 可写状态容器，语义与 Compose 的 `MutableState` 一致：
 * 读取 [value] 拿最新值，写入 [value] 即触发一次「广播」——所有订阅者按注册顺序收到新值。
 *
 * ```kotlin
 * val state: MutableState<Int> = stateOf(0)
 *
 * // 订阅（类似 collectAsState）
 * val subscription = state.subscribe { newValue -> println("value=$newValue") }
 *
 * state.value = 1          // 触发 onChanged(1)
 * state.value = 1          // 值未变化，不触发
 * state.update { it + 1 }  // 基于最新值计算后写入，触发 onChanged(2)
 *
 * subscription.dispose()   // 取消订阅
 * ```
 *
 * 与 Compose 的差异（实现见 [ImplMutableState]）：
 * - 不依赖 [android.os.Looper] 与快照系统，可在任意线程（含无 Looper 的 Hook 回调线程）读写；
 * - [subscribe] 立即回调一次当前值，相当于 Compose 首次组合时的取值 + `LaunchedEffect`，
 *   调用方无需自己补读一次；
 * - 写入是同步派发，回调在写入线程执行，见 [StateObserver]。
 */
interface MutableState<T> : State<T> {

    override var value: T

    /**
     * 订阅值变化：注册后立即收到一次当前 [value]，此后每次值真正改变时收到新值。
     *
     * 返回的 [StateSubscription] 必须被保存并在生命周期结束时 [StateSubscription.dispose]，
     * 否则持有本状态的订阅者会一起泄漏。
     */
    fun subscribe(observer: StateObserver<T>): StateSubscription

    /** 一次性订阅，等价于 `subscribe(StateObserver { block(it) })`，用于 lambda 写法。 */
    fun subscribe(block: (T) -> Unit): StateSubscription = subscribe(StateObserver(block))

    /**
     * 原子地基于最新 [value] 计算并写入新值，避免「读 - 改 - 写」被并发写入插队。
     *
     * @return 计算结果；即使与旧值相等也会返回，是否需要通知由值比较决定。
     */
    fun update(transform: (T) -> T): T {
        val newValue = transform(value)
        value = newValue
        return newValue
    }

    /** 解构：`val (readValue, writeValue) = state`，与 Compose 的 `val (value, setValue) = remember { ... }` 一致。 */
    operator fun component1(): T = value

    operator fun component2(): (T) -> Unit = { value = it }

}

/** 创建 [MutableState] 的工厂，与 `mutableStateOf` 的用法对齐。 */
fun <T> mutableStateOf(initialValue: T): MutableState<T> = ImplMutableState(initialValue)
