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

import android.car.Car
import android.content.Context
import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.commons.MutableState
import com.xiaopeng.xposed.speed.volume.module.service.commons.mutableStateOf
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.ConcurrentHashMap

internal class ImplRuntimeManager: IRuntimeManager, KoinComponent {

    private val mAppContext: Context by inject()

    @Volatile
    override var currentOffsetMb: Int = 0

    @Volatile
    override var carAudioService: Any? = null

    /**
     * 最近一次车速原始值，单位随属性而定；无有效值时为空。
     *
     * 写入即向订阅者广播，读取 [MutableState.value] 拿最新值。
     */
    override val currentSpeedRaw: MutableState<Float> = mutableStateOf(Float.NaN)

    @Volatile
    override var currentLevel: SdvcCompensationLevel = SdvcCompensationLevel.MEDIUM

    @Volatile
    override var replaying: Boolean = false

    private val mGainInfoByDevice = ConcurrentHashMap<Any, DeviceGainInfo>()

    private val mUnknownRangeLogged = ConcurrentHashMap.newKeySet<Int>()

    override val car: Car by lazy {
        Car.createCar(mAppContext)
    }

    override fun recordBaseGain(device: Any, baseMb: Int): DeviceGainInfo {
        val info = gainInfoOf(device)
        if (!replaying) {
            info.baseGainMb = baseMb
        }
        return info
    }

    override fun recordGainInfo(device: Any, busNumber: Int, minGainMb: Int, maxGainMb: Int, baseGainMb: Int) {
        val info = gainInfoOf(device)
        info.busNumber = busNumber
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
