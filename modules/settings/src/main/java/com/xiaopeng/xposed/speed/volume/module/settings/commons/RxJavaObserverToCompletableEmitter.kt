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

package com.xiaopeng.xposed.speed.volume.module.settings.commons

import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.observers.DisposableCompletableObserver

internal class RxJavaObserverToCompletableEmitter(private val mEmitter: CompletableEmitter) : DisposableCompletableObserver() {
    override fun onComplete() {
        mEmitter.onComplete()
    }

    override fun onError(e: Throwable) {
        mEmitter.onError(e)
    }
}
