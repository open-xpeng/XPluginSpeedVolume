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

package com.xiaopeng.xposed.speed.volume.module.service.managers

import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel

/**
 * 进程内共享运行时状态。
 *
 * 仅承载状态，不包含决策逻辑，供 Hook 回调以最小开销读写。
 * 以 Koin 单例形式提供，保证 Hook 与 Manager 访问同一实例。
 */
internal interface IRuntimeManager {

    /** 叠加到硬件增益上的偏移量，单位毫贝。 */
    var currentOffsetMb: Int

    /** 宿主 CarAudioService 实例。 */
    var carAudioService: Any?

    /** 最近一次车速原始值，单位 m/s；无有效值时为空。 */
    var currentSpeedRaw: Float

    /** 当前补偿档位。 */
    var currentLevel: SdvcCompensationLevel

    /** 记录用户音量基准值，重放时原样回填，避免偏移累加。 */
    fun recordBaseGain(device: Any, baseMb: Int)

    fun containsDevice(device: Any): Boolean

    fun baseGainEntries(): List<Map.Entry<Any, Int>>

    fun clear()

}
