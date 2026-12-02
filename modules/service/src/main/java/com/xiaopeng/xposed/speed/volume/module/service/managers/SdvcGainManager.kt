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

import com.google.common.eventbus.Subscribe
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationTable
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import org.joor.Reflect
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 音量随速补偿计算（SNDST-01-07 4.3）。
 *
 * 车速按 5 km/h 向下取整映射为表格行号：
 * - 跨到更高行取 Up 列；
 * - 跨到更低行取 Down 列；
 * - 同一行内波动保持原值，Up 与 Down 两列共同构成迟滞带。
 *
 * 计算结果写入 [IRuntimeManager.currentOffsetMb] 并重放增益，
 * 由 `CarAudioDeviceInfo#setCurrentGain` 的 Hook 叠加到用户音量基准上。
 */
internal class SdvcGainManager(private val mRuntimeManager: IRuntimeManager) {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mSdvcCompensationTable = SdvcCompensationTable()

    private var mLastBand: Int = NO_BAND

    /** 上一次跨行的方向，切换档位时沿用该方向取值（4.3.5）。 */
    private var mLastRising = true

    /** 车速事件入口，由 EventBus 投递。 */
    @Subscribe
    fun onVehicleSpeed(event: GuavaEventVehicleSpeed) {
        val band = mSdvcCompensationTable.bandOf(event.speed)
        if (band == mLastBand) {
            return
        }

        mLastRising = band > mLastBand
        mLastBand = band
        applyOffset()
    }

    /**
     * 切换补偿档位，按当前行号与上次变化方向立即重新取值（4.3.5）。
     *
     * 尚未收到车速事件时仅记录档位，待首个车速事件到达后生效。
     */
    fun setLevel(level: SdvcCompensationLevel) {
        mRuntimeManager.currentLevel = level
        if (mLastBand == NO_BAND) {
            return
        }
        applyOffset()
    }

    private fun applyOffset() {
        val level = mRuntimeManager.currentLevel
        val offsetMb = if (mLastRising) {
            mSdvcCompensationTable.upMb(level, mLastBand)
        } else {
            mSdvcCompensationTable.downMb(level, mLastBand)
        }
        if (offsetMb == mRuntimeManager.currentOffsetMb) {
            return
        }

        mRuntimeManager.currentOffsetMb = offsetMb
        replayGain()
        mLogger.info("SdvcGainManager:offset changed band={} offsetMb={} level={}", mLastBand, offsetMb, level.raw)
    }

    private fun replayGain() {
        for ((device, baseMb) in mRuntimeManager.baseGainEntries()) {
            Reflect.on(device).call("setCurrentGain", baseMb)
        }
    }

    private companion object {
        private const val NO_BAND = -1
    }

}
