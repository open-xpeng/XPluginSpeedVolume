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
import android.hardware.automotive.vehicle.V2_0.VehicleProperty
import com.google.common.eventbus.EventBus
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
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
 * 车速来源：`CarDrivingStateService#handlePropertyEvent(CarPropertyEvent)`。
 *
 * 系统已按 5Hz 订阅 PERF_VEHICLE_SPEED，此方法无需额外 VHAL 调用与权限即可获取车速。
 * 车速以事件形式投递到 EventBus，由补偿逻辑订阅消费。
 */
internal object CarDrivingStateServiceCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()
    private val mSdvcGainManager: SdvcGainManager by inject()
    private val mEventBus: EventBus by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    private var mLastLoggedSpeedKmh = -1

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

    private val mHandlePropertyEventHook: XC_MethodHook = object : XC_MethodHook() {

        override fun beforeHookedMethod(param: MethodHookParam) {
            val carPropertyEvent: CarPropertyEvent = param.args[0] as CarPropertyEvent
            val carPropertyValue: CarPropertyValue<*> = carPropertyEvent.carPropertyValue

            // 该方法同时处理手刹与档位事件，仅保留车速
            if (carPropertyValue.propertyId != VehicleProperty.PERF_VEHICLE_SPEED) {
                return
            }

            val rawSpeed = carPropertyValue.value as Float
            val speedKmh = rawSpeed * 3.6f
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

}
