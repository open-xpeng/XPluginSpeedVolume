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
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.roundToInt

internal object SdvcGainManagerChanged : (GuavaEventSpeedValue) -> Unit, KoinComponent {

    private val mRuntimeManager: IRuntimeManager by inject()

    private val mLogger: org.slf4j.Logger = org.slf4j.LoggerFactory.getLogger(this.javaClass.simpleName)

    private var mLastConfig: Map.Entry<Int, SdvcCompensationTable.Config> = SdvcCompensationTable.config.entries.first()

    @WorkerThread
    override fun invoke(speed: GuavaEventSpeedValue) {
        if (mRuntimeManager.level == SdvcCompensationLevel.OFF) {
            return
        }

        val nowBand: Int = speed.value.roundToInt() % 5
        mLogger.debug("SdvcGainManagerChanged:invoke: nowBand={}, mLastConfig={}", nowBand, mLastConfig.key)
        if (nowBand == mLastConfig.key) {
            return
        }
        val nextConfig: SdvcCompensationTable.Config = SdvcCompensationTable.config[nowBand]
                                                       ?: SdvcCompensationTable.config.getValue(key = 0)
        val item: SdvcCompensationTable.Item = when (mRuntimeManager.level) {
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

        // 表格单位为 dB，运行时统一按毫贝写入
        val offsetMb: Int = value * DB_TO_MB
        mLastConfig = SdvcCompensationTable.config.entries.firstOrNull { it.key == nowBand }
                      ?: SdvcCompensationTable.config.entries.first()
        mLogger.info(
            "SdvcGainManagerChanged:apply speed={} band={} rising={} offsetMb={} level={}",
            speed.value, nowBand, rising, offsetMb, mRuntimeManager.level.raw,
        )

//        val entries: List<Map.Entry<Any, DeviceGainInfo>> = mRuntimeManager.baseGainEntries()
//        if (entries.isEmpty()) {
//            mLogger.warn("SdvcGainManagerChanged:replay skipped, no device recorded offsetMb={}", offsetMb)
//            return
//        }
//
//        for ((key, value) in entries) {
//            Reflect.on(key).call("setCurrentGain", value.baseGainMb)
//        }
//
//        mLogger.info("SdvcGainManagerChanged:replay devices={} offsetMb={}", entries.size, offsetMb)
//
//        val unknownRangeCount: Int = entries.count { it.value.busNumber == DeviceGainInfo.BUS_UNKNOWN }
//        if (unknownRangeCount > 0) {
//            mLogger.warn("SdvcGainManagerChanged:replay devices without gain range count={} offsetMb={}", unknownRangeCount, offsetMb)
//        }

    }

    /** 表格单位（dB）到运行时单位（毫贝）的换算系数。 */
    private const val DB_TO_MB: Int = 100

}
