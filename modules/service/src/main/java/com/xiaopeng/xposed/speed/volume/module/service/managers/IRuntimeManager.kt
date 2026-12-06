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

import android.car.Car
import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.commons.MutableState

/**
 * 进程内共享运行时状态。
 *
 * 仅承载状态，不包含决策逻辑，以 Koin 单例形式提供给 Hook 与 Manager。
 */
internal interface IRuntimeManager {

    /** 叠加到硬件增益上的偏移量，单位毫贝。 */
    var currentOffsetMb: Int

    /** 宿主 CarAudioService 实例。 */
    var carAudioService: Any?

    /**
     * 最近一次车速原始值，单位随属性而定；无有效值时为空。
     *
     * 写入即向订阅者广播，读取 [MutableState.value] 拿最新值，无需订阅。
     */
    val currentSpeedRaw: MutableState<Float>

    /** 当前补偿档位。 */
    var currentLevel: SdvcCompensationLevel

    /** 是否正在重放增益；期间须拦住 [recordBaseGain]，避免把「基准 + 偏移」误存为新的基值。 */
    var replaying: Boolean

    val car: Car

    /**
     * 记录用户音量基准值，返回该设备的增益缓存。
     *
     * 设备首次出现时创建缓存，此时增益范围未知，钳制退化为放行，范围随后由 [recordGainInfo] 补齐。
     * [replaying] 为 true 时不刷新基准，避免偏移被累加进基准。
     */
    fun recordBaseGain(device: Any, baseMb: Int): DeviceGainInfo

    /** 记录设备的增益范围与基准值，由 `CarAudioService#init` 之后一次性调用。 */
    fun recordGainInfo(device: Any, busNumber: Int, minGainMb: Int, maxGainMb: Int, baseGainMb: Int)

    /** 全部已登记设备及其增益缓存快照，用于按当前偏移重放增益。 */
    fun baseGainEntries(): List<Map.Entry<Any, DeviceGainInfo>>

    /** 登记「该总线范围未知」告警已打过一次，返回 true 表示首次登记；回调高频，告警必须限频。 */
    fun markRangeUnknownLogged(busNumber: Int): Boolean

    fun clear()

}
