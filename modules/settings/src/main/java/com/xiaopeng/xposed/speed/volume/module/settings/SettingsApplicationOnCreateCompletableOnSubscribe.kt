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

package com.xiaopeng.xposed.speed.volume.module.settings

import android.content.Context
import com.xiaopeng.xposed.speed.volume.module.settings.commons.RxJavaObserverToCompletableEmitter
import com.xiaopeng.xposed.speed.volume.module.settings.commons.loader.HostClassFirstLoader
import com.xiaopeng.xposed.speed.volume.module.settings.managers.ISpeedVolumeManager
import com.xiaopeng.xposed.speed.volume.module.settings.managers.impls.ImplSpeedVolumeManager
import com.xiaopeng.xposed.speed.volume.module.settings.modules.LaboratoryFragmentCompletableOnSubscribe
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.loadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * 车机设置（`com.xiaopeng.car.settings`）进程入口。
 *
 * 由 app 侧 `XposedMain` 在 `Application#onCreate` 之后调用：
 * 1. 将本模块依赖注册到 app 已启动的 Koin 容器；
 * 2. 执行本进程的 Hook 安装链。
 *
 * 本模块刻意只做 UI 层注入（小鹏实验室设置入口），不依赖 `:modules:service`，
 * 设置进程内不会加载任何 CarService 侧 Hook 类，避免跨进程误装 Hook。
 */
object SettingsApplicationOnCreateCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {
    private val mAppContext: Context by inject()

    override fun subscribe(emitter: CompletableEmitter) {
        HostClassFirstLoader.injectClassLoader(requireNotNull(mAppContext.javaClass.classLoader))

        loadKoinModules(mKoinModule)

        val modules: Array<Completable> = arrayOf(
            Completable.create(LaboratoryFragmentCompletableOnSubscribe),
        )

        Completable.complete()
            .andThen(Completable.mergeArrayDelayError(*modules))
            .subscribe(RxJavaObserverToCompletableEmitter(mEmitter = emitter))
    }

    private val mKoinModule: Module = module {
        // @formatter:off
        single<ISpeedVolumeManager    > { ImplSpeedVolumeManager   () }
        // @formatter:on
    }

}
