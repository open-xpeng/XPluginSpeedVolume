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

package com.xiaopeng.xposed.speed.volume.module.service

import com.xiaopeng.xposed.speed.volume.module.service.commons.RxJavaObserverToCompletableEmitter
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.ISdvcGainManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.impls.ImplRuntimeManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.impls.ImplSdvcGainManager
import com.xiaopeng.xposed.speed.volume.module.service.modules.CarAudioDeviceInfoCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.modules.CarAudioServiceCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.modules.CarSpeedMonitorCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.modules.CarSpeedSimulateCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.modules.LoggerLevelConfigCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.modules.SdvcLevelMonitorCompletableOnSubscribe
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * CarService（`com.android.car`）进程入口。
 *
 * 由 app 侧 `XposedMain` 在 `Application#onCreate` 之后调用：
 * 1. 将本模块依赖注册到 app 已启动的 Koin 容器；
 * 2. 并行执行各功能模块的 Hook 安装链。
 */
object CarServiceApplicationOnCreateCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    override fun subscribe(emitter: CompletableEmitter) {
        loadKoinModules(mKoinModule)

        val modules: Array<Completable> = arrayOf(
            Completable.create(LoggerLevelConfigCompletableOnSubscribe),
            Completable.create(CarAudioDeviceInfoCompletableOnSubscribe),
            Completable.create(CarAudioServiceCompletableOnSubscribe),
            Completable.create(CarSpeedMonitorCompletableOnSubscribe),
            Completable.create(CarSpeedSimulateCompletableOnSubscribe),
            Completable.create(SdvcLevelMonitorCompletableOnSubscribe),
            Completable.create(get<ISdvcGainManager>().init()),
        )

        Completable.complete()
            .andThen(Completable.mergeArrayDelayError(*modules))
            .subscribe(RxJavaObserverToCompletableEmitter(mEmitter = emitter))
    }

    private val mKoinModule: Module = module {
        // @formatter:off
        single<IRuntimeManager > { ImplRuntimeManager () }
        single<ISdvcGainManager> { ImplSdvcGainManager() }
        // @formatter:on
    }


}
