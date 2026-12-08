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
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 补偿档位来源：`Settings.Global` 的 `xplugin_sdvc_level`，取值 0~3 对应关、低、中、高
 *
 * 可通过 `adb shell settings put global xplugin_sdvc_level 2` 切换。
 */
internal object SdvcLevelMonitorCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {
    private const val KEY = "xplugin_sdvc_level"

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mHandler: Handler by inject()
    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()

    override fun subscribe(emitter: CompletableEmitter) {
        val observer = LevelContentObserver(mHandler)
        mAppContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(KEY), false, observer)
        observer.onChange(true)
        emitter.onComplete()
    }

    private class LevelContentObserver(handler: Handler) : ContentObserver(handler) {

        override fun onChange(selfChange: Boolean) {
            try {
                onChangeCatching(selfChange)
            } catch (t: Throwable) {
                mLogger.error("SdvcLevelMonitorCompletableOnSubscribe:onChange", t)
            }
        }

        private fun onChangeCatching(selfChange: Boolean) {
            val value: String? = Settings.Global.getString(mAppContext.contentResolver, KEY)
            if (value.isNullOrBlank()) {
                mLogger.warn("SdvcLevelMonitorCompletableOnSubscribe:onChangeCatching value is blank, selfChange={}", selfChange)
                return
            }

            val level: SdvcCompensationLevel = SdvcCompensationLevel.from(value = value.trim(), onFail = SdvcCompensationLevel.OFF.value)
            mRuntimeManager.level = GuavaEventSdvcLevel(value = level)
            mLogger.info("SdvcLevelMonitorCompletableOnSubscribe:onChangeCatching level={} raw={}", level.value, value)
        }
    }

}
