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
 * 该方法是 AAOS 音量链路上唯一的硬件增益出口，入参为毫贝（mB）基准值。
 * 回调职责：
 * 1. 记录入参作为用户音量基准，供重放时原样回填，避免偏移累加；
 * 2. 将入参替换为 `基准 + 当前偏移`。
 *
 * 该回调在音量调节与增益重放时高频执行，内部不做反射与对象分配，
 * 仅读取一个 volatile 字段并完成一次加法。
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

    private val mSetCurrentGainMethodHook: XC_MethodHook = object : XC_MethodHook() {

        override fun beforeHookedMethod(param: MethodHookParam) {
            val device = param.thisObject
            val baseMb = param.args[0] as Int
            mRuntimeManager.recordBaseGain(device, baseMb)

            val offsetMb = mRuntimeManager.currentOffsetMb
            if (offsetMb == 0) {
                return
            }
            param.args[0] = baseMb + offsetMb
        }
    }

}
