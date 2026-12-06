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
import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationTable
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import org.joor.Reflect
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.abs

/**
 * 音量随速补偿计算（SNDST-01-07 4.3）。
 *
 * 车速按 5 km/h 向下取整映射为表格行号：
 * - 跨到更高行取 Up 列；
 * - 跨到更低行取 Down 列；
 * - 同一行内波动保持原值，Up 与 Down 两列共同构成迟滞带。
 *
 * 跨行本身还叠加一层回差（[HYSTERESIS_KMH]）：车速必须越过行边界
 * `HYSTERESIS_KMH` 以上才真正换行。实测低速蠕行时车速在 5.0 km/h、20.0 km/h
 * 等边界上下抖动，仅靠表格双列仍会反复触发重放，表现为可听见的音量抖动。
 *
 * 计算结果写入 [IRuntimeManager.currentOffsetMb] 并重放增益，
 * 由 `CarAudioDeviceInfo#setCurrentGain` 的 Hook 叠加到用户音量基准上。
 */
internal class SdvcGainManager(private val mRuntimeManager: IRuntimeManager) {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mSdvcCompensationTable = SdvcCompensationTable()

    /**
     * 车速事件由异步事件总线投递（线程池），档位切换由 ContentObserver 在主线程执行，
     * 二者会并发读写本类的状态；用一把锁保证「读行号 → 判定方向 → 改动偏移 → 重放增益」原子完成。
     * 锁只在跨行这种低频路径上获取，高频的同行采样走快速路径不加锁。
     */
    private val mLock = Any()

    private var mLastBand: Int = NO_BAND

    /** 上一次跨行的方向，切换档位时沿用该方向取值（4.3.5）。 */
    private var mLastRising = true

    /** 车速事件入口，由 EventBus 投递。 */
    @Subscribe
    fun onVehicleSpeed(event: GuavaEventVehicleSpeed) {
        val rawBand = mSdvcCompensationTable.bandOf(event.speed)

        // 快速路径：同一下标直接返回，避免高频事件抢占锁
        if (rawBand == mLastBand) {
            return
        }

        synchronized(mLock) {
            val band = resolveBand(rawBand, event.speed)
            if (band == mLastBand) {
                return
            }

            mLastRising = band > mLastBand
            mLastBand = band

            // 每次跨行必定记录一条，行号跨越是低频事件（每 5 km/h 一次），可直接观察补偿是否生效
            val offsetMb = applyOffset()
            mLogger.info(
                "SdvcGainManager:band changed speed={} band={} rising={} offsetMb={} level={}",
                event.speed, band, mLastRising, offsetMb, mRuntimeManager.currentLevel.raw,
            )
        }
    }

    /**
     * 切换补偿档位，按当前行号与上次变化方向立即重新取值（4.3.5）。
     *
     * 尚未收到车速事件时仅记录档位，待首个车速事件到达后生效。
     */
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
     * 跨行回差：车速必须真正越过行边界 [HYSTERESIS_KMH] 才允许换行。
     *
     * 行边界取「两个行号之间的 5 km/h 整数倍」：
     * - 上行时边界为 `(mLastBand + 1) * 5`，车速需 ≥ 边界 + 回差；
     * - 下行时边界为 `mLastBand * 5`，车速需 ≤ 边界 - 回差。
     *
     * 首个车速事件（[NO_BAND]）不做回差，直接采用实测行号。
     */
    private fun resolveBand(rawBand: Int, speedKmh: Float): Int {
        if (mLastBand == NO_BAND || rawBand == mLastBand) {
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
     * 应用当前行号的偏移量。
     *
     * 即使偏移量与上次相同也会重放一次，不能以「值是否变化」作为重放条件：
     * 宿主会在播放切换、音量组重建、`synchronizeCurrentGainIndex()` 回写等时机
     * 直接把 `setCurrentGain` 打回基准值，此时偏移已被硬件侧抹掉。
     * 若跨行时表值恰好没变就跳过重放，偏移将永久丢失，表现为「补偿完全没有生效」。
     *
     * @return 应用后的偏移量，单位毫贝。
     */
    private fun applyOffset(): Int {
        val level = mRuntimeManager.currentLevel
        val offsetMb = if (mLastRising) {
            mSdvcCompensationTable.upMb(level, mLastBand)
        } else {
            mSdvcCompensationTable.downMb(level, mLastBand)
        }

        val changed = offsetMb != mRuntimeManager.currentOffsetMb
        mRuntimeManager.currentOffsetMb = offsetMb
        if (changed) {
            mLogger.info("SdvcGainManager:offset changed band={} offsetMb={} level={}", mLastBand, offsetMb, level.raw)
        }
        replayGain(offsetMb)
        return offsetMb
    }

    /**
     * 按基准值重放全部设备增益，实际叠加的偏移由 `setCurrentGain` 的 Hook 完成。
     *
     * 重放的是基准而非“基准 + 偏移”，即使重复调用也不会让偏移累加。
     */
    private fun replayGain(offsetMb: Int) {
        val entries = mRuntimeManager.baseGainEntries()
        if (entries.isEmpty()) {
            mLogger.warn("SdvcGainManager:replay skipped, no device recorded offsetMb={}", offsetMb)
            return
        }

        // 置位重放标记：`setCurrentGain` 的 Hook 会在此期间收到自己发出的调用，
        // 必须让 recordBaseGain 跳过基准刷新，否则偏移会被当成新的用户音量存进基准，越叠越偏
        mRuntimeManager.replaying = true
        try {
            for ((device, info) in entries) {
                Reflect.on(device).call("setCurrentGain", info.baseGainMb)
            }
        } finally {
            mRuntimeManager.replaying = false
        }
        mLogger.info("SdvcGainManager:replay devices={} offsetMb={}", entries.size, offsetMb)

        // 范围未知说明 `CarAudioService#init` 的 Hook 没拿到设备清单，钳制会退化为放行
        val unknownRangeCount = entries.count { it.value.busNumber == DeviceGainInfo.BUS_UNKNOWN }
        if (unknownRangeCount > 0) {
            mLogger.warn("SdvcGainManager:replay devices without gain range count={} offsetMb={}", unknownRangeCount, offsetMb)
        }
    }

    private companion object {

        private const val NO_BAND = -1

        /** 与表格一致的 5 km/h 分带粒度。 */
        private const val BAND_KMH = 5

        /**
         * 跨行回差，单位 km/h。
         *
         * 实测车速以 0.075 km/h 为一档上报，边界附近抖动明显；
         * 取 1 km/h 可吃掉 4.95~5.05、19.9~20.1 这类低速抖动，同时不影响正常加减速的补偿跟随。
         */
        private const val HYSTERESIS_KMH = 1.0f

    }

}
