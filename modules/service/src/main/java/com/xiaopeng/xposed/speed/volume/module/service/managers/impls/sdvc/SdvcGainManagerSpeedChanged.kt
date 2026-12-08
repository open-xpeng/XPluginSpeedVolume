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

package com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc

import androidx.annotation.WorkerThread
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationTable
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.ISdvcGainManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.concurrent.withLock

internal object SdvcGainManagerSpeedChanged : (GuavaEventSpeedValue) -> Unit, KoinComponent {

    private val mRuntimeManager: IRuntimeManager by inject()
    private val mSdvcGainManager: ISdvcGainManager by inject()

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    /**
     * 当前补偿量对应的车速分带，-1 表示尚未计算过
     */
    private var mCompensationBand: Int = -1

    /**
     * 当前补偿量对应的补偿档位
     */
    private var mCompensationLevel: SdvcCompensationLevel = SdvcCompensationLevel.OFF

    /**
     * 最近一次车速变化的方向，true 表示加速，false 表示减速。
     *
     * 分带未变时没有方向可言（例如只切换补偿档位），此处沿用上一次的方向，
     */
    private var mSpeedRising: Boolean = true

    @WorkerThread
    override fun invoke(speed: GuavaEventSpeedValue) {
        try {
            invokeCatching(speed = speed)
        } catch (t: Throwable) {
            mLogger.error("SdvcGainManagerSpeedChanged:invoke", t)
        }
    }

    private fun invokeCatching(speed: GuavaEventSpeedValue) {
        val changed: Boolean = mSdvcGainManager.lock.withLock {
            invokeWithLocked(speed = speed)
        }
        if (changed.not()) {
            return
        }
        for (reflect in mRuntimeManager.audioVolumeGroups) {
            val index: Int = reflect.call("getCurrentGainIndex").get()
            reflect.call("setCurrentGainIndex", index)
        }
    }

    /**
     * 计算当前应使用的补偿量。
     */
    @WorkerThread
    private fun invokeWithLocked(speed: GuavaEventSpeedValue): Boolean {
        if (speed.value.isInfinite()) {
            return false
        }

        // 向下分带：车速落在 [nowBand, nowBand + 5) 区间内都按 nowBand 这一档查表
        val nowBand: Int = ((speed.value.coerceAtLeast(minimumValue = 0f) / 5).toInt() * 5).coerceIn(0, 200)
        mLogger.debug("SdvcGainManagerSpeedChanged:invoke: nowBand={}, mCompensationBand={}", nowBand, mCompensationBand)

        val level: SdvcCompensationLevel = mRuntimeManager.level.value
        if ((level == SdvcCompensationLevel.OFF) && (mRuntimeManager.gainOffsetMb == 0)) {
            return false
        }
        if ((nowBand == mCompensationBand) && (mCompensationLevel == level)) {
            return false
        }

        val nextConfig: SdvcCompensationTable.Config = SdvcCompensationTable.config.getValue(key = nowBand)
        val item: SdvcCompensationTable.Item = when (level) {
            SdvcCompensationLevel.OFF    -> SdvcCompensationTable.Item(up = 0, down = 0)
            SdvcCompensationLevel.LOW    -> nextConfig.low
            SdvcCompensationLevel.MEDIUM -> nextConfig.medium
            SdvcCompensationLevel.HIGH   -> nextConfig.high
        }

        when {
            nowBand > mCompensationBand -> mSpeedRising = true
            nowBand < mCompensationBand -> mSpeedRising = false
        }

        val value: Int = when (mSpeedRising) {
            true  -> item.up
            false -> item.down
        }
        mLogger.debug("SdvcGainManagerSpeedChanged:invokeWithLocked: item={}", item)
        mLogger.debug("SdvcGainManagerSpeedChanged:invokeWithLocked: speedRising={}, value={}", mSpeedRising, value)

        // 表内单位为 dB，系统增益单位为毫贝（1 dB = 100 mB）
        val offsetMb: Int = value * 100

        mCompensationBand = nowBand
        mCompensationLevel = level

        val changed: Boolean = offsetMb != mRuntimeManager.gainOffsetMb
        mRuntimeManager.gainOffsetMb = offsetMb

        mLogger.debug("SdvcGainManagerSpeedChanged:invokeWithLocked: changed={}, offsetMb={}", changed, offsetMb)
        return changed
    }

}
