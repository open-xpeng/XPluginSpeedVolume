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

import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationTable
import com.xiaopeng.xposed.speed.volume.module.service.commons.StateSubscription
import org.joor.Reflect
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.abs

/**
 * 音量随速补偿计算。
 *
 * 车速按 5 km/h 向下取整映射为表格行号：跨到更高行取 Up 列，跨到更低行取 Down 列，
 * 同一行内波动保持原值，两列共同构成迟滞带；跨行另需越过 [HYSTERESIS_KMH] 回差。
 *
 * 结果写入 [IRuntimeManager.currentOffsetMb] 并重放增益，
 * 由 `CarAudioDeviceInfo#setCurrentGain` 的 Hook 叠加到用户音量基准上。
 */
internal class SdvcGainManager(private val mRuntimeManager: IRuntimeManager) {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mSdvcCompensationTable = SdvcCompensationTable()

    /** 车速回调与档位切换来自不同线程，用它保证「判定行号 → 改偏移 → 重放增益」原子完成。 */
    private val mLock = Any()

    private var mLastBand: Int = NO_BAND

    /** 上一次跨行的方向，切换档位时沿用该方向取值。 */
    private var mLastRising = true

    /** 车速状态订阅，构造时接上，随对象常驻。 */
    private val mSpeedSubscription: StateSubscription =
        mRuntimeManager.currentSpeedRaw.subscribe(::onVehicleSpeed)

    /** 车速入口。非有限值直接忽略：首帧订阅会回调初始值 [Float.NaN]。 */
    fun onVehicleSpeed(speedKmh: Float) {
        if (!speedKmh.isFinite()) {
            return
        }

        val rawBand = mSdvcCompensationTable.bandOf(speedKmh)

        // 同一下标直接返回，避免高频采样抢占锁
        if (rawBand == mLastBand) {
            return
        }

        synchronized(mLock) {
            val band = resolveBand(rawBand, speedKmh)
            if (band == mLastBand) {
                return
            }

            mLastRising = band > mLastBand
            mLastBand = band

            val offsetMb = applyOffset()
            mLogger.info(
                "SdvcGainManager:band changed speed={} band={} rising={} offsetMb={} level={}",
                speedKmh, band, mLastRising, offsetMb, mRuntimeManager.currentLevel.raw,
            )
        }
    }

    /** 切换补偿档位，按当前行号与上次变化方向立即重新取值；尚未收到车速时只记录档位。 */
    fun setLevel(level: SdvcCompensationLevel) {
        synchronized(mLock) {
            mRuntimeManager.currentLevel = level
            if (mLastBand == NO_BAND) {
                return
            }
            val offsetMb = applyOffset()
            mLogger.info("SdvcGainManager:level applied level={} band={} offsetMb={}", level.raw, mLastBand, offsetMb)
        }
    }

    /**
     * 按回差修正行号：上行边界为 `(mLastBand + 1) * BAND_KMH`，下行边界为 `mLastBand * BAND_KMH`，
     * 车速距边界不足 [HYSTERESIS_KMH] 时保持原行号。首个事件（[NO_BAND]）直接采用实测行号。
     */
    private fun resolveBand(rawBand: Int, speedKmh: Float): Int {
        if ((mLastBand == NO_BAND) || (rawBand == mLastBand)) {
            return rawBand
        }
        val boundaryKmh = if (rawBand > mLastBand) {
            (mLastBand + 1) * BAND_KMH
        } else {
            mLastBand * BAND_KMH
        }
        return if (abs(speedKmh - boundaryKmh) >= HYSTERESIS_KMH) rawBand else mLastBand
    }

    /**
     * 应用当前行号的偏移量，单位毫贝。
     *
     * 偏移量未变化也要重放：宿主在播放切换、音量组重建等时机会把增益打回基准值，
     * 跳过重放会让偏移永久丢失。
     */
    private fun applyOffset(): Int {
        val level = mRuntimeManager.currentLevel
        val offsetMb = if (mLastRising) {
            mSdvcCompensationTable.upMb(level, mLastBand)
        } else {
            mSdvcCompensationTable.downMb(level, mLastBand)
        }

        if (offsetMb != mRuntimeManager.currentOffsetMb) {
            mLogger.info("SdvcGainManager:offset changed band={} offsetMb={} level={}", mLastBand, offsetMb, level.raw)
        }
        mRuntimeManager.currentOffsetMb = offsetMb

        replayGain(offsetMb)
        return offsetMb
    }

    /** 按基准值重放全部设备增益，偏移由 `setCurrentGain` 的 Hook 叠加，重复调用不会累加。 */
    private fun replayGain(offsetMb: Int) {
        val entries = mRuntimeManager.baseGainEntries()
        if (entries.isEmpty()) {
            mLogger.warn("SdvcGainManager:replay skipped, no device recorded offsetMb={}", offsetMb)
            return
        }

        // 重放期间 Hook 会收到自己发出的调用，置位标记让 recordBaseGain 跳过基准刷新，避免偏移累加
        mRuntimeManager.replaying = true
        try {
            for ((device, info) in entries) {
                Reflect.on(device).call("setCurrentGain", info.baseGainMb)
            }
        } finally {
            mRuntimeManager.replaying = false
        }
        mLogger.info("SdvcGainManager:replay devices={} offsetMb={}", entries.size, offsetMb)

        val unknownRangeCount = entries.count { it.value.busNumber == DeviceGainInfo.BUS_UNKNOWN }
        if (unknownRangeCount > 0) {
            mLogger.warn("SdvcGainManager:replay devices without gain range count={} offsetMb={}", unknownRangeCount, offsetMb)
        }
    }

    private companion object {

        private const val NO_BAND = -1

        /** 与表格一致的 5 km/h 分带粒度。 */
        private const val BAND_KMH = 5

        /** 跨行回差，单位 km/h；车速以 0.075 km/h 为一档上报，取 1 km/h 可吃掉边界抖动。 */
        private const val HYSTERESIS_KMH = 1.0f

    }
}
