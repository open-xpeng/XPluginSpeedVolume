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
import com.xiaopeng.xposed.speed.volume.module.service.beans.DeviceGainInfo
import com.xiaopeng.xposed.speed.volume.module.service.commons.XC_MethodHookSafe
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 注入点：`com.android.car.audio.CarAudioDeviceInfo#setCurrentGain(int)`。
 *
 * 该方法是 AAOS 音量链路上唯一的硬件增益出口，入参为毫贝基准值。
 * 回调记录入参作为用户音量基准，并把入参替换为「基准 + 当前偏移」，钳制在设备增益范围内。
 *
 * 钳制仅在增益范围就绪后执行：`CarAudioService#init` 之前宿主就会调用一次 `setCurrentGain`，
 * 此时范围未知，若仍钳制会把增益拍到默认边界上而静音。
 *
 * 回调高频执行，内部不做反射与对象分配，仅访问已缓存的 [DeviceGainInfo] 字段。
 */
internal object CarAudioDeviceInfoCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        mHookHandle = XposedHelpers.findAndHookMethod("com.android.car.audio.CarAudioDeviceInfo", mAppContext.classLoader, "setCurrentGain", Int::class.java, mSetCurrentGainMethodHook)
        mLogger.info("CarAudioDeviceInfoCompletableOnSubscribe:setCurrentGain hooked")
        emitter.onComplete()
    }

    private val mSetCurrentGainMethodHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun beforeHookedMethodCatching(param: MethodHookParam) {
            val device = param.thisObject
            val baseMb = param.args[0] as Int
            val info = mRuntimeManager.recordBaseGain(device, baseMb)

            val offsetMb = mRuntimeManager.currentOffsetMb
            if (offsetMb == 0) {
                return
            }

            val requestedMb = baseMb + offsetMb
            // 范围未就绪时直接放行请求值，否则 coerceIn 会把增益拍到边界上而静音
            val appliedMb = if (info.rangeKnown) {
                requestedMb.coerceIn(info.minGainMb, info.maxGainMb)
            } else {
                logUnknownRange(info)
                requestedMb
            }
            param.args[0] = appliedMb

            logClamp(info, requestedMb, appliedMb)
        }
    }

    /** 仅在越界且请求值变化时打印；未被钳制时复位标记，使下次重新越界仍能被记录。 */
    private fun logClamp(info: DeviceGainInfo, requestedMb: Int, appliedMb: Int) {
        if (appliedMb == requestedMb) {
            info.lastClampedRequestMb = DeviceGainInfo.NO_CLAMP
            return
        }
        if (info.lastClampedRequestMb == requestedMb) {
            return
        }
        info.lastClampedRequestMb = requestedMb

        mLogger.warn(
            "CarAudioDeviceInfoCompletableOnSubscribe:clamp bus={} requested={} applied={} range=[{}, {}]",
            info.busNumber, requestedMb, appliedMb, info.minGainMb, info.maxGainMb,
        )
    }

    /** 增益范围未就绪时放行补偿，并按总线号限频告警一次。 */
    private fun logUnknownRange(info: DeviceGainInfo) {
        if (!mRuntimeManager.markRangeUnknownLogged(info.busNumber)) {
            return
        }
        mLogger.warn(
            "CarAudioDeviceInfoCompletableOnSubscribe:range unknown bus={} skip clamp, offsetMb={}",
            info.busNumber, mRuntimeManager.currentOffsetMb,
        )
    }

}
