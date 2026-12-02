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
import android.media.AudioGain
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.joor.Reflect
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 缓存 `CarAudioService` 实例，并在其 `init()` 之后打印各音量组/设备的增益范围。
 *
 * `init()` 内部会对每个 zone 调用 `synchronizeCurrentGainIndex()`，触发一次
 * `setCurrentGain`，此时设备基准缓存已就绪。
 *
 * 输出的增益范围用于判断设备是否存在正增益余量。
 */
internal object CarAudioServiceCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        mHookHandle = XposedHelpers.findAndHookMethod("com.android.car.audio.CarAudioService", mAppContext.classLoader, "init", mInitMethodHook)
        mLogger.info("CarAudioServiceCompletableOnSubscribe:init hooked")
        emitter.onComplete()
    }

    private val mInitMethodHook: XC_MethodHook = object : XC_MethodHook() {

        override fun afterHookedMethod(param: MethodHookParam) {
            val carAudioService = param.thisObject
            mRuntimeManager.carAudioService = carAudioService
            dumpDevices(carAudioService)
        }
    }

    /**
     * 遍历全部音区、音量组与音频设备，输出增益范围与步进。
     *
     * 宿主保证 `mCarAudioZones` 非空数组，`getVolumeGroups()` 返回非空数组，
     * `getBusNumbers()` 返回的总线号必定能取到设备，故不做类型与空值判断。
     */
    private fun dumpDevices(carAudioService: Any) {
        val zones: Array<Any> = Reflect.on(carAudioService).get("mCarAudioZones")

        for (zoneObject in zones) {
            val groups: Array<Any> = Reflect.on(zoneObject).call("getVolumeGroups").get()

            for (groupObject in groups) {
                val groupIndex: Int = Reflect.on(groupObject).call("getCurrentGainIndex").get()
                val busNumbers: IntArray = Reflect.on(groupObject).call("getBusNumbers").get()

                for (busNumber in busNumbers) {
                    val device: Any = Reflect.on(groupObject).call("getCarAudioDeviceInfoForBus", busNumber).get()
                    val minGainMb: Int = Reflect.on(device).call("getMinGain").get()
                    val maxGainMb: Int = Reflect.on(device).call("getMaxGain").get()
                    val defaultGainMb: Int = Reflect.on(device).call("getDefaultGain").get()
                    val audioGain: AudioGain = Reflect.on(device).call("getAudioGain").get()
                    val stepMb: Int = audioGain.stepValue()

                    mLogger.info(
                        "CarAudioServiceCompletableOnSubscribe:device bus={} min={} max={} default={} step={} groupIndex={}",
                        busNumber, minGainMb, maxGainMb, defaultGainMb, stepMb, groupIndex,
                    )
                    if (mRuntimeManager.containsDevice(device)) {
                        continue
                    }
                    mRuntimeManager.recordBaseGain(device, minGainMb + stepMb * groupIndex)
                }
            }
        }
    }

}
