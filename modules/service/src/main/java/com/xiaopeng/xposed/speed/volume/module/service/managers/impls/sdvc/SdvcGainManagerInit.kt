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

package com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc

import com.google.common.eventbus.EventBus
import com.google.common.eventbus.Subscribe
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.commons.RxJavaObserverToCompletableEmitter
import com.xiaopeng.xposed.speed.volume.module.service.managers.ISdvcGainManager
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class SdvcGainManagerInit : CompletableOnSubscribe, KoinComponent {

    override fun subscribe(emitter: CompletableEmitter) {
        val modules: Array<Completable> = arrayOf(
            Completable.create(GuavaMonitorSpeedChangedObserver())
        )

        Completable.mergeArrayDelayError(*modules)
            .subscribe(RxJavaObserverToCompletableEmitter(mEmitter = emitter))
    }

    private class GuavaMonitorSpeedChangedObserver : CompletableOnSubscribe, KoinComponent, AutoCloseable {

        private val mGuavaEventBus: EventBus by inject()
        private val mSdvcGainManager: ISdvcGainManager by inject()

        override fun subscribe(emitter: CompletableEmitter) {
            mGuavaEventBus.register(this)
            emitter.onComplete()
        }

        override fun close() {
            mGuavaEventBus.unregister(this)
        }

        @Subscribe
        @Suppress("unused")
        fun onSpeedValueChanged(speed: GuavaEventSpeedValue) {
            mSdvcGainManager.onSpeedChanged(value = speed)
        }

        @Subscribe
        @Suppress("unused")
        fun onSpeedValueChanged(level: GuavaEventSdvcLevel) {
            mSdvcGainManager.onLevelChanged(value = level)
        }
    }

}
