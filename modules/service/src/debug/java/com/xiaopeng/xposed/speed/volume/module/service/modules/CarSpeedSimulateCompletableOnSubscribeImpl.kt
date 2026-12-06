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

package com.xiaopeng.xposed.speed.volume.module.service.modules

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.provider.Settings
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 模拟车速入口的 debug 实现。
 *
 * 写入 `Settings.Global` 的 `debug_xplugin_sdvc_speed_kmh` 即视为收到一条同等车速的 VHAL 事件，
 * 与真实车速走同一条通路（[IRuntimeManager.currentSpeedRaw] → `SdvcGainManager`）。
 * 回调固定在主线程，避免并发修改补偿状态。
 */
internal object CarSpeedSimulateCompletableOnSubscribeImpl : CarSpeedSimulateCompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()
    private val mHandler: Handler by inject()

    private var mObserver: ContentObserver? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mObserver != null) {
            emitter.onComplete()
            return
        }

        registerObserver(emitter)
    }

    /** 监听模拟车速配置，写入即模拟一条同等车速的车速事件。 */
    private fun registerObserver(emitter: CompletableEmitter) {
        val observer = object : ContentObserver(mHandler) {
            override fun onChange(selfChange: Boolean) {
                try {
                    applySimulatedSpeed()
                } catch (t: Throwable) {
                    mLogger.error("CarSpeedSimulateCompletableOnSubscribe:onChange", t)
                }
            }
        }

        mAppContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(SIMULATE_SPEED_KEY), false, observer)
        mObserver = observer
        mLogger.info("CarSpeedSimulateCompletableOnSubscribe:entry enabled key={}", SIMULATE_SPEED_KEY)

        emitter.onComplete()
    }

    /** 读取配置并写入车速状态；配置缺失或非法时保持原值。 */
    private fun applySimulatedSpeed() {
        val rawText = Settings.Global.getString(mAppContext.contentResolver, SIMULATE_SPEED_KEY)
        if (rawText.isNullOrBlank()) {
            mLogger.warn("CarSpeedSimulateCompletableOnSubscribe:value is blank key={}", SIMULATE_SPEED_KEY)
            return
        }

        val speedKmh = rawText.trim().toFloatOrNull()
        if ((speedKmh == null) || !speedKmh.isFinite()) {
            mLogger.warn("CarSpeedSimulateCompletableOnSubscribe:invalid value text={}", rawText)
            return
        }

        mRuntimeManager.currentSpeedRaw.value = speedKmh
        mLogger.info("CarSpeedSimulateCompletableOnSubscribe:speed={}", speedKmh)
    }

    /** 模拟车速配置键。 */
    private const val SIMULATE_SPEED_KEY = "debug_xplugin_sdvc_speed_kmh"

}
