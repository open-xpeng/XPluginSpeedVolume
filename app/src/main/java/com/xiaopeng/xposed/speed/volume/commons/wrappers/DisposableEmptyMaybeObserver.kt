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

package com.xiaopeng.xposed.speed.volume.commons.wrappers

import io.reactivex.rxjava3.observers.DisposableMaybeObserver
import io.reactivex.rxjava3.observers.DisposableSingleObserver
import org.slf4j.Logger
import org.slf4j.LoggerFactory

class DisposableEmptyMaybeObserver<T : Any> : DisposableMaybeObserver<T>() {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    override fun onSuccess(t: T) {
        mLogger.debug("DisposableEmptySingleObserver:onSuccess: t={}", t)
    }

    override fun onError(e: Throwable) {
        mLogger.error("DisposableEmptySingleObserver:onError", e)
    }

    override fun onComplete() {
        mLogger.debug("DisposableEmptyMaybeObserver:onComplete: CALLING")
    }
}
