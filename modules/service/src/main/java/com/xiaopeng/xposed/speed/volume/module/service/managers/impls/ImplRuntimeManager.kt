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

package com.xiaopeng.xposed.speed.volume.module.service.managers.impls

import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import java.util.concurrent.ConcurrentHashMap

internal class ImplRuntimeManager: IRuntimeManager {

    @Volatile
    override var currentOffsetMb: Int = 0

    @Volatile
    override var carAudioService: Any? = null

    @Volatile
    override var currentSpeedRaw: Float = Float.NaN

    @Volatile
    override var currentLevel: SdvcCompensationLevel = SdvcCompensationLevel.MEDIUM

    @Volatile
    override var replaying: Boolean = false

    private val mGainInfoByDevice = ConcurrentHashMap<Any, DeviceGainInfo>()

    private val mUnknownRangeLogged = ConcurrentHashMap.newKeySet<Int>()

    override fun recordBaseGain(device: Any, baseMb: Int): DeviceGainInfo {
        val info = gainInfoOf(device)
        // 重放期间的回调是模块自己发出的，入参即基准值本身（未叠加偏移），
        // 若照旧写入会让基准被反复刷新；此处只返回缓存供 Hook 读取范围做钳制
        if (!replaying) {
            info.baseGainMb = baseMb
        }
        return info
    }

    override fun recordGainInfo(device: Any, busNumber: Int, minGainMb: Int, maxGainMb: Int, baseGainMb: Int) {
        // 原地更新而非替换，避免正在使用旧引用的 Hook 回调读到已废弃的对象
        val info = gainInfoOf(device)
        info.busNumber = busNumber
        // 先写边界、再把 rangeKnown 置 true：rangeKnown 是 volatile，写它之前的普通写
        // 与 volatile 写构成 happens-before，回调侧先读 rangeKnown 再读边界即可读到完整范围
        info.minGainMb = minGainMb
        info.maxGainMb = maxGainMb
        info.baseGainMb = baseGainMb
        info.rangeKnown = true
    }

    override fun baseGainEntries(): List<Map.Entry<Any, DeviceGainInfo>> {
        return ArrayList(mGainInfoByDevice.entries)
    }

    override fun markRangeUnknownLogged(busNumber: Int): Boolean {
        return mUnknownRangeLogged.add(busNumber)
    }

    override fun clear() {
        mGainInfoByDevice.clear()
        mUnknownRangeLogged.clear()
        currentOffsetMb = 0
        replaying = false
    }

    private fun gainInfoOf(device: Any): DeviceGainInfo {
        val cached = mGainInfoByDevice[device]
        if (cached != null) {
            return cached
        }
        val created = DeviceGainInfo()
        return mGainInfoByDevice.putIfAbsent(device, created) ?: created
    }

}
