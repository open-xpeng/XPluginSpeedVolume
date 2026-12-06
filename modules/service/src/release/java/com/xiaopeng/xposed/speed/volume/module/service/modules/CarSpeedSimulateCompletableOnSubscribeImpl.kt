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

import io.reactivex.rxjava3.core.CompletableEmitter

/**
 * 模拟车速入口的 release 空实现。
 *
 * 不做任何注册，也不含任何模拟键字符串；空实现体极短，
 * R8 会把它连同 [CarSpeedSimulateCompletableOnSubscribe] 的调用点一并内联并消除，
 * 因此量产包内不存在任何模拟车速通路。
 */
internal object CarSpeedSimulateCompletableOnSubscribeImpl : CarSpeedSimulateCompletableOnSubscribe {

    override fun subscribe(emitter: CompletableEmitter) {
        emitter.onComplete()
    }

}
