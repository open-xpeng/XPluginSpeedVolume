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

package com.xiaopeng.xposed.speed.volume.module.settings.managers.impls

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import com.xiaopeng.xposed.speed.volume.module.settings.commons.constants.ConstantHost
import com.xiaopeng.xposed.speed.volume.module.settings.managers.ISpeedVolumeManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

internal class ImplSpeedVolumeManager : ISpeedVolumeManager, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()

    private val mContentResolver: ContentResolver by lazy { mAppContext.contentResolver }

    override fun getLevel(): Int {
        val raw: String? = Settings.Global.getString(mContentResolver, ConstantHost.SETTINGS_GLOBAL_KEY_LEVEL)

        // 从未设置过，按关闭处理，属正常首次启动路径
        if (raw.isNullOrBlank()) {
            mLogger.info("ImplSpeedVolumeManager:getLevel not set yet, default to OFF")
            return LEVEL_OFF
        }

        val parsed: Int? = raw.trim().toIntOrNull()
        if (parsed == null) {
            mLogger.error("ImplSpeedVolumeManager:getLevel malformed value raw={}, fallback to OFF", raw)
            return LEVEL_OFF
        }

        if (parsed !in LEVEL_OFF..LEVEL_HIGH) {
            mLogger.error("ImplSpeedVolumeManager:getLevel out of range raw={}, fallback to OFF", raw)
            return LEVEL_OFF
        }
        return parsed
    }

    override fun setLevel(value: Int) {
        if (value !in LEVEL_OFF..LEVEL_HIGH) {
            mLogger.warn("ImplSpeedVolumeManager:setLevel out of range value={}", value)
            return
        }

        val success: Boolean = Settings.Global.putInt(mContentResolver, ConstantHost.SETTINGS_GLOBAL_KEY_LEVEL, value)
        mLogger.info("ImplSpeedVolumeManager:setLevel value={}, success={}", value, success)
    }

    private companion object {

        const val LEVEL_OFF = 0

        const val LEVEL_HIGH = 3

    }

}
