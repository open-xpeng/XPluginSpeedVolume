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

package com.xiaopeng.xposed.speed.volume.module.instrument

import com.xiaopeng.xposed.speed.volume.module.instrument.modules.JniInterfaceCompletableOnSubscribe
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import io.reactivex.rxjava3.observers.DisposableCompletableObserver

/**
 * 仪表盘（`com.xiaopeng.instrument`）进程入口。
 *
 * 由 app 侧 `XposedMain` 在 `Application#onCreate` 之后调用，并行执行本进程的 Hook 安装链。
 *
 * 本模块刻意不依赖 `:modules:service`，仪表盘进程内不会加载任何 CarService 侧 Hook 类，
 * 避免跨进程误装 Hook。
 */
object InstrumentApplicationOnCreateCompletableOnSubscribe : CompletableOnSubscribe {

    override fun subscribe(emitter: CompletableEmitter) {
        val modules: Array<Completable> = arrayOf(
            Completable.create(JniInterfaceCompletableOnSubscribe),
        )

        Completable.complete()
            .andThen(Completable.mergeArrayDelayError(*modules))
            .subscribe(ObserverToCompletableEmitter(mEmitter = emitter))
    }

    private class ObserverToCompletableEmitter(private val mEmitter: CompletableEmitter) : DisposableCompletableObserver() {
        override fun onComplete() {
            mEmitter.onComplete()
        }

        override fun onError(e: Throwable) {
            mEmitter.onError(e)
        }
    }

}
