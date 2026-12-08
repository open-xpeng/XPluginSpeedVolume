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
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.concurrent.withLock
import kotlin.math.roundToInt

internal object SdvcGainManagerSpeedChanged : (GuavaEventSpeedValue) -> Unit, KoinComponent {

    private val mRuntimeManager: IRuntimeManager by inject()
    private val mSdvcGainManager: ISdvcGainManager by inject()

    private val mLogger: org.slf4j.Logger = org.slf4j.LoggerFactory.getLogger(this.javaClass.simpleName)

    private var mLastConfig: Map.Entry<Int, SdvcCompensationTable.Config> = SdvcCompensationTable.config.entries.first()

    @WorkerThread
    override fun invoke(speed: GuavaEventSpeedValue) {
        mSdvcGainManager.lock.withLock {
            invokeWithLocked(speed = speed)
        }
    }

    @WorkerThread
    private fun invokeWithLocked(speed: GuavaEventSpeedValue) {
        if (mRuntimeManager.level.value == SdvcCompensationLevel.OFF) {
            return
        }

        val nowBand: Int = ((speed.value.coerceAtLeast(minimumValue = 0f).roundToInt() / 5) * 5).coerceIn(0, 200)
        mLogger.debug("SdvcGainManagerChanged:invoke: nowBand={}, mLastConfig={}", nowBand, mLastConfig.key)
        if (nowBand == mLastConfig.key) {
            return
        }
        val nextConfig: SdvcCompensationTable.Config = SdvcCompensationTable.config[nowBand]
                                                       ?: SdvcCompensationTable.config.getValue(key = 0)
        val item: SdvcCompensationTable.Item = when (mRuntimeManager.level.value) {
            SdvcCompensationLevel.OFF    -> throw IllegalStateException()
            SdvcCompensationLevel.LOW    -> nextConfig.low
            SdvcCompensationLevel.MEDIUM -> nextConfig.medium
            SdvcCompensationLevel.HIGH   -> nextConfig.high
        }

        val rising: Boolean = nowBand > mLastConfig.key
        val value: Int = when (rising) {
            true  -> item.up
            false -> item.down
        }
        mLogger.debug("SdvcGainManagerChanged:invokeWithLocked: item={}", item)
        mLogger.debug("SdvcGainManagerChanged:invokeWithLocked: rising={}, value={}", rising, value)

        // 设置增益

    }

}
