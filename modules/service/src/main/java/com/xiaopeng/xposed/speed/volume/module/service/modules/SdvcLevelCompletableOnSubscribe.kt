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
import android.os.Looper
import android.provider.Settings
import com.xiaopeng.xposed.speed.volume.module.service.managers.SdvcGainManager
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 补偿档位来源：Settings.Global 的 `xplugin_sdvc_level`，取值 0~3 对应关、低、中、高。
 *
 * 设置页未实现前，可通过下列命令切换档位：
 * `adb shell settings put global xplugin_sdvc_level 0|1|2|3`。
 * 键不存在时使用默认中档；恢复出厂设置清空该键后回落到默认值。
 *
 * 读取配置、切换档位与增益重放均在主线程执行，避免与 Hook 回调并发访问设备基准表。
 */
internal object SdvcLevelCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mSdvcGainManager: SdvcGainManager by inject()

    private var mLevelObserver: ContentObserver? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mLevelObserver != null) {
            emitter.onComplete()
            return
        }

        val handler = Handler(Looper.getMainLooper())
        val observer = LevelContentObserver(handler)
        mAppContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(KEY), false, observer)
        mLevelObserver = observer

        // 首次读取同样投递到主线程，保证与后续变更走同一线程，与增益重放串行
        handler.post { applyLevel() }
        emitter.onComplete()
    }

    /** 监听档位变化，回调固定在主线程执行。 */
    private class LevelContentObserver(handler: Handler) : ContentObserver(handler) {

        override fun onChange(selfChange: Boolean) {
            applyLevel()
        }

    }

    /**
     * 读取配置并下发档位。
     *
     * 同时打印键是否存在：`getInt` 的默认值与“键恰好等于默认值”无法区分，
     * 排查配置是否生效时需要区分这两种情况。
     */
    private fun applyLevel() {
        val resolver = mAppContext.contentResolver
        val rawText: String? = Settings.Global.getString(resolver, KEY)
        val raw = Settings.Global.getInt(resolver, KEY, SdvcCompensationLevel.MEDIUM.raw)
        val level = SdvcCompensationLevel.fromRaw(raw)
        mSdvcGainManager.setLevel(level)
        mLogger.info("SdvcLevelCompletableOnSubscribe:level={} raw={} setting={}", level.raw, raw, rawText ?: "<absent>")
    }

    private const val KEY = "xplugin_sdvc_level"

}
