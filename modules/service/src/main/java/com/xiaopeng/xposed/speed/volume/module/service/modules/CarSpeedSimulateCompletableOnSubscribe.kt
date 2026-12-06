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

package com.xiaopeng.xposed.speed.volume.module.service.modules

import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe

/**
 * 模拟车速入口。
 *
 * 实车验证补偿需要跑到 60 km/h 以上，且不应往 VHAL 注入假的整车车速
 * （`VCU_RAW_CAR_SPEED` 会被驾驶状态、UX 限制等多处订阅，注入存在实际风险），
 * 因此提供一条由 `Settings.Global` 驱动的模拟通路：
 *
 * ```
 * adb shell settings put global debug_xplugin_sdvc_speed_kmh 60   # 模拟 60 km/h
 * adb shell settings put global debug_xplugin_sdvc_speed_kmh 0    # 回落到静止
 * adb shell settings delete global debug_xplugin_sdvc_speed_kmh   # 关闭该入口
 * ```
 *
 * 本类型在 `src/debug` 与 `src/release` 各有一份实现：
 * - debug 变体：注册 [android.database.ContentObserver]，把配置值转成车速事件；
 * - release 变体：`subscribe` 空实现，R8 会把它连同调用点一并消除，
 *   量产包内既无模拟代码也无模拟键字符串。
 *
 * 装配方只需按模块惯例调用 `Completable.create(...)`，无需感知变体差异。
 */
internal interface CarSpeedSimulateCompletableOnSubscribe : CompletableOnSubscribe {

    override fun subscribe(emitter: CompletableEmitter)

}
