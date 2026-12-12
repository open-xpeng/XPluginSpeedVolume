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
import android.car.hardware.property.CarPropertyManager
import android.car.hardware.vcu.CarVcuManager
import android.hardware.automotive.vehicle.V2_0.VehicleProperty
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 车速监控。
 */
internal object CarSpeedMonitorCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mRuntimeManager: IRuntimeManager by inject()

    override fun subscribe(emitter: CompletableEmitter) {
        val vcuManager = mRuntimeManager.car.getCarManager(Car.XP_VCU_SERVICE) as CarVcuManager
        vcuManager.registerPropCallback(listOf(VehicleProperty.VCU_RAW_CAR_SPEED), mCarVcuEventCallback)

        // 两种方式都正常
        // val carPropertyManager = mRuntimeManager.car.getCarManager(Car.PROPERTY_SERVICE) as CarPropertyManager
        // carPropertyManager.registerCallback(mPropertyVcuSpeedCallback, VehicleProperty.VCU_RAW_CAR_SPEED, 0f)
        emitter.onComplete()
    }

    /**
     *
     */
    private val mPropertyVcuSpeedCallback: CarPropertyManager.CarPropertyEventCallback<Float> = object : CarPropertyManager.CarPropertyEventCallback<Float> {
        override fun onChangeEvent(carPropertyValue: CarPropertyValue<Float>) {
            try {
                onChangeEventCatching(carPropertyValue)
            } catch (t: Throwable) {
                mLogger.error("CarSpeedMonitorCompletableOnSubscribe:mPropertyVcuSpeedCallback:onChangeEvent", t)
            }
        }

        private fun onChangeEventCatching(carPropertyValue: CarPropertyValue<Float>) {
            val speedKmh = carPropertyValue.value
            if (speedKmh.isFinite().not()) {
                mLogger.warn("CarSpeedMonitorCompletableOnSubscribe:mPropertyVcuSpeedCallback:onChangeEventCatching invalid speed value={}", speedKmh)
                return
            }
            mLogger.debug("CarSpeedMonitorCompletableOnSubscribe:mPropertyVcuSpeedCallback:onChangeEventCatching speedKmh={}", speedKmh)
            mRuntimeManager.speed = GuavaEventSpeedValue(value = speedKmh)
        }


        override fun onErrorEvent(propertyId: Int, zone: Int) {
            mLogger.error("CarSpeedMonitorCompletableOnSubscribe:mPropertyVcuSpeedCallback:onChangeEventCatching propertyId={} zone={}", propertyId, zone)
        }

    }

    /**
     * 车速属性回调。
     *
     * 只注册车速一个属性，故无需按属性 ID 过滤。
     */
    private val mCarVcuEventCallback: CarVcuManager.CarVcuEventCallback<Float> = object : CarVcuManager.CarVcuEventCallback<Float> {

        override fun onChangeEvent(carPropertyValue: CarPropertyValue<Float>) {
            try {
                onChangeEventCatching(carPropertyValue)
            } catch (t: Throwable) {
                mLogger.error("CarSpeedMonitorCompletableOnSubscribe:onChangeEvent", t)
            }
        }

        private fun onChangeEventCatching(carPropertyValue: CarPropertyValue<Float>) {
            val speedKmh = carPropertyValue.value
            if (speedKmh.isFinite().not()) {
                mLogger.warn("CarSpeedMonitorCompletableOnSubscribe:invalid speed value={}", speedKmh)
                return
            }
            if (mLogger.isDebugEnabled) {
                mLogger.debug("CarSpeedMonitorCompletableOnSubscribe:onChangeEventCatching: speedKmh={}", speedKmh)
            }
            mRuntimeManager.speed = GuavaEventSpeedValue(value = speedKmh)
        }

        override fun onErrorEvent(propertyId: Int, zone: Int) {
            mLogger.error("CarSpeedMonitorCompletableOnSubscribe:onErrorEvent propertyId={} zone={}", propertyId, zone)
        }
    }


}
