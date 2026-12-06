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
 * 模拟车速入口，由 `Settings.Global` 的 `debug_xplugin_sdvc_speed_kmh` 驱动，
 * 便于不跑实车也能验证补偿：`adb shell settings put global debug_xplugin_sdvc_speed_kmh 60`，
 * `delete` 该键即关闭入口。
 *
 * `src/debug` 提供真实实现，`src/release` 为空实现，R8 会连同调用点一并消除。
 */
internal interface CarSpeedSimulateCompletableOnSubscribe : CompletableOnSubscribe {

    override fun subscribe(emitter: CompletableEmitter)

}
