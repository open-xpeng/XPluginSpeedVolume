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

import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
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

    private val mBaseGainMbByDevice = ConcurrentHashMap<Any, Int>()

    override fun recordBaseGain(device: Any, baseMb: Int) {
        mBaseGainMbByDevice[device] = baseMb
    }

    override fun containsDevice(device: Any): Boolean {
        return mBaseGainMbByDevice.containsKey(device)
    }

    override fun baseGainEntries(): List<Map.Entry<Any, Int>> {
        return ArrayList(mBaseGainMbByDevice.entries)
    }

    override fun clear() {
        mBaseGainMbByDevice.clear()
        currentOffsetMb = 0
    }

}
