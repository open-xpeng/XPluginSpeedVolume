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

package com.xiaopeng.xposed.speed.volume.module.service.beans

/**
 * 单个 `CarAudioDeviceInfo` 的增益状态缓存。
 *
 * `setCurrentGain` 回调位于硬件增益出口，频率高，不允许在内部做反射读取增益上下限；
 * 增益范围由 `CarAudioService#init` 期间一次性写入本对象，回调只做字段读写与一次比较。
 *
 * 宿主在 `init` 之前就可能触发 `setCurrentGain`（`synchronizeCurrentGainIndex`），
 * 此时范围未知，默认值取整数极值使钳制退化为放行。
 */
internal class DeviceGainInfo {

    /** 设备所在总线号，仅用于日志定位；未枚举前为 [BUS_UNKNOWN]。 */
    @Volatile
    var busNumber: Int = BUS_UNKNOWN

    /** 设备允许的最小增益，单位毫贝。 */
    @Volatile
    var minGainMb: Int = Int.MIN_VALUE

    /** 设备允许的最大增益，单位毫贝。 */
    @Volatile
    var maxGainMb: Int = Int.MAX_VALUE

    /** 用户音量基准值，单位毫贝；重放时原样回填，避免偏移累加。 */
    @Volatile
    var baseGainMb: Int = 0

    /** 上次被钳制时请求的增益，仅用于日志限频；[NO_CLAMP] 表示当前未被钳制。 */
    @Volatile
    var lastClampedRequestMb: Int = NO_CLAMP

    /**
     * 增益范围是否已由 `CarAudioService#init` 写入。
     *
     * 未就绪时 [minGainMb] 为 [Int.MIN_VALUE]、[maxGainMb] 为 [Int.MAX_VALUE]，
     * 本身已使钳制退化为放行；本标记用于在回调侧显式跳过钳制并限频告警，
     * 避免「范围被误写为 0」这类异常情况下把增益拍成 0 而静音。
     */
    @Volatile
    var rangeKnown: Boolean = false

    companion object {

        /** 增益范围未知。 */
        const val BUS_UNKNOWN: Int = -1

        /** 当前未被钳制；真实增益为毫贝量级，不会取到该值。 */
        const val NO_CLAMP: Int = Int.MIN_VALUE

    }

}
