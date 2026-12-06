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
import com.google.common.eventbus.EventBus
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 模拟车速入口的 debug 实现。
 *
 * 监听 `Settings.Global` 的 `debug_xplugin_sdvc_speed_kmh`，写入数值即视为收到
 * 一条同等车速的 VHAL 事件，走与真实车速**完全相同**的下游通路
 * （`currentSpeedRaw` → EventBus → `SdvcGainManager` → 增益重放）。
 *
 * 回调固定投递到主线程，与档位监听（`SdvcLevelCompletableOnSubscribe`）保持同一线程模型，
 * 避免两路并发修改补偿状态。
 */
internal object CarSpeedSimulateCompletableOnSubscribeImpl : CarSpeedSimulateCompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()
    private val mEventBus: EventBus by inject()

    private var mObserver: ContentObserver? = null

    /** 最近一次已投递的模拟车速，避免 ContentObserver 重复回调时重复投递。 */
    private var mLastSimulateSpeedKmh = Float.NaN

    override fun subscribe(emitter: CompletableEmitter) {
        if (mObserver != null) {
            emitter.onComplete()
            return
        }

        val handler = Handler(Looper.getMainLooper())
        val observer = SimulateSpeedContentObserver(handler) { applySimulateSpeed() }
        mAppContext.contentResolver.registerContentObserver(Settings.Global.getUriFor(SIMULATE_SPEED_KEY), false, observer)
        mObserver = observer
        mLogger.info("CarSpeedSimulateCompletableOnSubscribe:simulate speed entry enabled key={}", SIMULATE_SPEED_KEY)

        // 启动时若已存在模拟值，立即生效，便于 adb 设置后重启验证
        handler.post { applySimulateSpeed() }
        emitter.onComplete()
    }

    /** 监听模拟车速变更，回调固定在主线程。 */
    private class SimulateSpeedContentObserver(handler: Handler, private val mOnChanged: () -> Unit) : ContentObserver(handler) {

        override fun onChange(selfChange: Boolean) {
            mOnChanged()
        }

    }

    /**
     * 读取模拟车速并投递事件。
     *
     * 键不存在或二次解析失败时静默返回：删除该键即等于关闭模拟入口，
     * 此时真实 VHAL 车速成为唯一数据源。
     */
    private fun applySimulateSpeed() {
        val rawText: String? = try {
            Settings.Global.getString(mAppContext.contentResolver, SIMULATE_SPEED_KEY)
        } catch (e: Throwable) {
            mLogger.error("CarSpeedSimulateCompletableOnSubscribe:read simulate speed failed", e)
            return
        }

        if (rawText == null) {
            mLastSimulateSpeedKmh = Float.NaN
            return
        }

        val speedKmh = rawText.trim().toFloatOrNull() ?: run {
            mLogger.warn("CarSpeedSimulateCompletableOnSubscribe:invalid simulate speed text={}", rawText)
            return
        }

        if (speedKmh == mLastSimulateSpeedKmh) {
            return
        }
        mLastSimulateSpeedKmh = speedKmh

        mRuntimeManager.currentSpeedRaw = speedKmh
        mEventBus.post(GuavaEventVehicleSpeed(speed = speedKmh))
        mLogger.info("CarSpeedSimulateCompletableOnSubscribe:simulate speed={} kmh={}", speedKmh, speedKmh)
    }

    /** 模拟车速配置键，写入即模拟一条同等车速的车速事件。 */
    private const val SIMULATE_SPEED_KEY = "debug_xplugin_sdvc_speed_kmh"

}
