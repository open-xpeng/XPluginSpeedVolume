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

import android.car.media.ICarAudio
import android.content.Context
import android.media.AudioGain
import com.xiaopeng.xposed.speed.volume.module.service.commons.XC_MethodHookSafe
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
 * 缓存 `CarAudioService` 实例，并在其 `init()` 之后枚举各音量组与设备的增益范围。
 *
 * `init()` 内会为每个 zone 调用 `synchronizeCurrentGainIndex()`，届时设备基准缓存已就绪。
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

    private val mInitMethodHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun afterHookedMethodCatching(param: MethodHookParam) {
            val carAudioService = param.thisObject as ICarAudio.Stub

            val zones: Array<Any> = Reflect.on(carAudioService).get("mCarAudioZones")

            for (zoneObject in zones) {
                val groups: Array<Any> = Reflect.on(zoneObject).call("getVolumeGroups").get()

                for (groupObject in groups) {
                    val groupIndex: Int = Reflect.on(groupObject).call("getCurrentGainIndex").get()
                    val busNumbers: IntArray = Reflect.on(groupObject).call("getBusNumbers").get()

                    for (busNumber in busNumbers) {
                        val device: Reflect = Reflect.on(groupObject).call("getCarAudioDeviceInfoForBus", busNumber)
                        val minGainMb: Int = device.call("getMinGain").get()
                        val maxGainMb: Int = device.call("getMaxGain").get()
                        val defaultGainMb: Int = device.call("getDefaultGain").get()
                        val audioGain: AudioGain = device.call("getAudioGain").get()
                        val stepMb: Int = audioGain.stepValue()

                        val baseGainMb = minGainMb + stepMb * groupIndex
                        val headroomMb = maxGainMb - baseGainMb

                        mLogger.info(
                            "CarAudioServiceCompletableOnSubscribe:device bus={} min={} max={} default={} step={} groupIndex={} base={} headroom={}",
                            busNumber, minGainMb, maxGainMb, defaultGainMb, stepMb, groupIndex, baseGainMb, headroomMb,
                        )
                        if (headroomMb <= 0) {
                            mLogger.warn("CarAudioServiceCompletableOnSubscribe:no headroom bus={} base={} max={}", busNumber, baseGainMb, maxGainMb)
                        }
                    }
                }

            }
        }
    }

}
