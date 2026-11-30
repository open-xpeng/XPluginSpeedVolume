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

package com.xiaopeng.xposed.speed.volume.managers.impls.dexkit

import android.content.Context
import com.xiaopeng.xposed.speed.volume.commons.wrappers.CompletableOnSubscribeWrapper
import com.xiaopeng.xposed.speed.volume.managers.impls.ImplDexKitManager
import io.reactivex.rxjava3.core.CompletableEmitter
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.luckypray.dexkit.DexKitBridge

class DexKitManagerInitOnSubscribe(val impl: ImplDexKitManager) : CompletableOnSubscribeWrapper, KoinComponent {

    private val mAppContext: Context by inject()

    override fun subscribe(emitter: CompletableEmitter) {
        System.loadLibrary("dexkit")
        impl.mDexKitBridge = DexKitBridge.create(loader = mAppContext.classLoader, useMemoryDexFile = true)
        emitter.onComplete()
    }

}
