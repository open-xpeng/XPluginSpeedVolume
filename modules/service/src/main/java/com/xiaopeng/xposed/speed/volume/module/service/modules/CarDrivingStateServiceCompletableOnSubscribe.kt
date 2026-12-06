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

import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyEvent
import android.content.Context
import com.google.common.eventbus.EventBus
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
import com.xiaopeng.xposed.speed.volume.module.service.commons.XC_MethodHookSafe
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.SdvcGainManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.roundToInt

/**
 * 车速来源（标准 AAOS 路径）：`CarDrivingStateService#handlePropertyEvent(CarPropertyEvent)`。
 *
 * 该服务只在 VHAL 实现了标准属性时才订阅到车速，因此本 Hook 仅对标准车型有效。
 * 本车（XiaoPeng D55）的 VHAL 未实现 `PERF_VEHICLE_SPEED`，此方法收不到车速，
 * 实际车速由 [CarPropertyServiceCompletableOnSubscribe] 提供；两者同时命中时
 * 重复投递同一车速对补偿无影响（行号未变即忽略）。
 */
internal object CarDrivingStateServiceCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()
    private val mSdvcGainManager: SdvcGainManager by inject()
    private val mEventBus: EventBus by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    private var mLastLoggedSpeedKmh = -1

    /** 上次告警的异常值类型，用于限频，避免 5Hz 无效值刷屏。 */
    private var mLastUnexpectedClass: String? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        mHookHandle = XposedHelpers.findAndHookMethod("com.android.car.CarDrivingStateService", mAppContext.classLoader, "handlePropertyEvent", CarPropertyEvent::class.java, mHandlePropertyEventHook)
        mEventBus.register(mSdvcGainManager)
        mLogger.info("CarDrivingStateServiceCompletableOnSubscribe:handlePropertyEvent hooked")
        emitter.onComplete()
    }

    private val mHandlePropertyEventHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun beforeHookedMethodCatching(param: MethodHookParam) {
            val carPropertyEvent: CarPropertyEvent = param.args[0] as CarPropertyEvent
            val carPropertyValue: CarPropertyValue<*> = carPropertyEvent.carPropertyValue

            // 该方法同时处理手刹与档位事件，仅保留车速
            val propertyId = carPropertyValue.propertyId
            if (propertyId != VENDOR_VCU_RAW_CAR_SPEED) {
                return
            }

            // 不同 VHAL 实现下发的数值类型不一致（Float/Integer），强转会抛异常并被 Hook 基类吞掉
            val speedValue = carPropertyValue.value
            if (speedValue !is Number) {
                logUnexpectedSpeedValue(speedValue)
                return
            }
            val rawSpeed = speedValue.toFloat()
            if (!rawSpeed.isFinite()) {
                logUnexpectedSpeedValue(rawSpeed)
                return
            }

            // 车机侧该属性即以 km/h 下发，此处不做换算
            val speedKmh = rawSpeed
            mRuntimeManager.currentSpeedRaw = rawSpeed
            // 经事件总线投递，补偿逻辑异常不影响本回调
            mEventBus.post(GuavaEventVehicleSpeed(speed = speedKmh))

            // 按整 km/h 限频，避免 5Hz 车速刷新日志
            val roundedSpeedKmh = speedKmh.roundToInt()
            if (roundedSpeedKmh == mLastLoggedSpeedKmh) {
                return
            }
            mLastLoggedSpeedKmh = roundedSpeedKmh
            mLogger.info("CarDrivingStateServiceCompletableOnSubscribe:speed raw={} kmh={}", rawSpeed, speedKmh)
        }
    }

    /** 仅在异常值类型首次出现或发生变化时打印，便于定位 VHAL 类型不匹配。 */
    private fun logUnexpectedSpeedValue(value: Any?) {
        val className = value?.javaClass?.name ?: "null"
        if (className == mLastUnexpectedClass) {
            return
        }
        mLastUnexpectedClass = className
        mLogger.warn("CarDrivingStateServiceCompletableOnSubscribe:unexpected speed value={} class={}", value, className)
    }

    /** 厂商私有车速属性，float 标量，单位 km/h。 */
    private const val VENDOR_VCU_RAW_CAR_SPEED = 0x21601225

}
