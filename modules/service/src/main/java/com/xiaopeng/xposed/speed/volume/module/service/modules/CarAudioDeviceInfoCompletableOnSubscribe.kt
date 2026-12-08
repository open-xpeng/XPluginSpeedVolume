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
 *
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

            // 系统给出的原增益不做改动，只在其上叠加随速补偿量
            val offsetMb: Int = mRuntimeManager.gainOffsetMb
            if (offsetMb == 0) {
                mLogger.trace("CarAudioDeviceInfoCompletableOnSubscribe:beforeHookedMethodCatching: device={}, baseMb={}", device, baseMb)
                return
            }

            // 系统可能因为静音或保护把增益压到极限值，叠加后必须夹回合法区间
            val minGainMb: Int = Reflect.on(device).call("getMinGain").get()
            val maxGainMb: Int = Reflect.on(device).call("getMaxGain").get()
            val targetMb: Int = (baseMb + offsetMb).coerceIn(minGainMb, maxGainMb)

            param.args[0] = targetMb
            mLogger.debug("CarAudioDeviceInfoCompletableOnSubscribe:beforeHookedMethodCatching: device={}, baseMb={}, offsetMb={}, targetMb={}", device, baseMb, offsetMb, targetMb)
        }

    }


}
