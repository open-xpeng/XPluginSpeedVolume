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

import android.car.Car
import android.car.hardware.CarPropertyValue
import android.car.hardware.vcu.CarVcuManager
import android.hardware.automotive.vehicle.V2_0.VehicleProperty
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.roundToInt

/**
 * 车速监控。
 *
 * 经 `Car#getCarManager(Car.XP_VCU_SERVICE)` 取得 [CarVcuManager]，订阅厂商属性
 * `VCU_RAW_CAR_SPEED`。不依赖宿主内部方法签名，也不要求宿主把车速订阅到某个服务。
 *
 * 回调运行在 CarService 的 Binder 线程，只写入 [IRuntimeManager.currentSpeedRaw]。
 */
internal object CarSpeedMonitorCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mRuntimeManager: IRuntimeManager by inject()

    private val mSpeedPropertyIds = listOf(VehicleProperty.VCU_RAW_CAR_SPEED)

    private var mSubscribed = false

    /** 上次打日志的整 km/h 值，用于限频。 */
    private var mLastLoggedSpeedKmh = -1

    override fun subscribe(emitter: CompletableEmitter) {
        if (mSubscribed) {
            emitter.onComplete()
            return
        }
        mSubscribed = true

        val vcuManager = mRuntimeManager.car.getCarManager(Car.XP_VCU_SERVICE) as CarVcuManager
        vcuManager.registerPropCallback(mSpeedPropertyIds, mCarVcuEventCallback)
        mLogger.info("CarSpeedMonitorCompletableOnSubscribe:VCU speed callback registered")

        emitter.onComplete()
    }

    /**
     * 车速属性回调。
     *
     * 只注册车速一个属性，故无需按属性 ID 过滤。
     */
    private val mCarVcuEventCallback = object : CarVcuManager.CarVcuEventCallback<Float> {

        override fun onChangeEvent(carPropertyValue: CarPropertyValue<Float>) {
            try {
                onChangeEventCatching(carPropertyValue)
            } catch (t: Throwable) {
                mLogger.error("CarSpeedMonitorCompletableOnSubscribe:onChangeEvent", t)
            }
        }

        override fun onErrorEvent(propertyId: Int, zone: Int) {
            mLogger.warn("CarSpeedMonitorCompletableOnSubscribe:onErrorEvent propertyId={} zone={}", propertyId, zone)
        }
    }

    private fun onChangeEventCatching(carPropertyValue: CarPropertyValue<Float>) {
        val speedKmh = carPropertyValue.value
        if (!speedKmh.isFinite()) {
            mLogger.warn("CarSpeedMonitorCompletableOnSubscribe:invalid speed value={}", speedKmh)
            return
        }

        mRuntimeManager.currentSpeedRaw.value = speedKmh

        val roundedSpeedKmh = speedKmh.roundToInt()
        if (roundedSpeedKmh == mLastLoggedSpeedKmh) {
            return
        }
        mLastLoggedSpeedKmh = roundedSpeedKmh
        mLogger.info("CarSpeedMonitorCompletableOnSubscribe:speed={}", speedKmh)
    }

}
