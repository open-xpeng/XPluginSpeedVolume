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
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 模拟车速入口的 debug 实现。
 *
 * 写入 `Settings.Global` 的 `debug_xplugin_sdvc_speed_kmh` 即视为收到一条同等车速的 VHAL 事件，
 * 与真实车速走同一条通路（[IRuntimeManager.speed] → `SdvcGainManager`）。
 * 回调固定在主线程，避免并发修改补偿状态。
 */
internal object CarSpeedSimulateCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private const val SIMULATE_SPEED_KEY = "debug_xplugin_sdvc_speed_kmh"

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mHandler: Handler by inject()
    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()

    private var mObserver: ContentObserver? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mObserver != null) {
            emitter.onComplete()
            return
        }

        mAppContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(SIMULATE_SPEED_KEY), false, mContentResolverObserver)
        mObserver = mContentResolverObserver
        mLogger.info("CarSpeedSimulateCompletableOnSubscribe:entry enabled key={}", SIMULATE_SPEED_KEY)

        emitter.onComplete()
    }

    private val mContentResolverObserver: ContentObserver = object : ContentObserver(mHandler) {
        override fun onChange(selfChange: Boolean) {
            try {
                onChangeCatching(selfChange)
            } catch (t: Throwable) {
                mLogger.error("CarSpeedSimulateCompletableOnSubscribe:onChange", t)
            }
        }

        private fun onChangeCatching(selfChange: Boolean) {
            val rawText = Settings.Global.getString(mAppContext.contentResolver, SIMULATE_SPEED_KEY)
            if (rawText.isNullOrBlank()) {
                mLogger.error("CarSpeedSimulateCompletableOnSubscribe:ContentObserver:onChangeCatching value is blank, selfChange={}", selfChange)
                return
            }

            val speedKmh = rawText.trim().toFloatOrNull()
            if (speedKmh == null || speedKmh.isFinite().not()) {
                mLogger.warn("CarSpeedSimulateCompletableOnSubscribe:ContentObserver:onChangeCatching speedKmh value text={}", rawText)
                return
            }

            mRuntimeManager.speed = GuavaEventSpeedValue(value = speedKmh)
            mLogger.info("CarSpeedSimulateCompletableOnSubscribe:ContentObserver:onChangeCatching speed={}", speedKmh)
        }
    }

}
