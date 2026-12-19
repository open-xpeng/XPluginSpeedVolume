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

package com.xiaopeng.xposed.speed.volume.module.settings.modules

import android.content.Context
import android.view.View
import android.view.ViewGroup
import com.xiaopeng.xposed.speed.volume.module.settings.commons.XC_MethodHookSafe
import com.xiaopeng.xposed.speed.volume.module.settings.ui.view.SpeedVolumeItemViewFactory
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

internal object LaboratoryFragmentCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mAppContext: Context by inject()
    private var mHookHandle: XC_MethodHook.Unhook? = null
    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        mHookHandle = XposedHelpers.findAndHookMethod("com.xiaopeng.car.settingslibrary.ui.fragment.LaboratoryFragment", mAppContext.classLoader, "initView", View::class.java, mInitViewMethodHook)
        mLogger.info("LaboratoryFragmentCompletableOnSubscribe:initView hooked")
        emitter.onComplete()
    }

    private val mInitViewMethodHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun afterHookedMethodCatching(param: MethodHookParam) {
            SpeedVolumeItemViewFactory(view = param.args[0] as ViewGroup)
        }

    }

}
