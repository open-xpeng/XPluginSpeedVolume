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

package com.xiaopeng.xposed.speed.volume

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.annotation.Keep
import com.google.common.eventbus.AsyncEventBus
import com.google.common.eventbus.EventBus
import com.google.common.eventbus.SubscriberExceptionContext
import com.google.common.eventbus.SubscriberExceptionHandler
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.xiaopeng.xposed.speed.volume.managers.ILoggerManager
import com.xiaopeng.xposed.speed.volume.managers.impls.ImplLoggerManager
import com.xiaopeng.xposed.speed.volume.module.instrument.InstrumentApplicationOnCreateCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.service.CarServiceApplicationOnCreateCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.module.settings.SettingsApplicationOnCreateCompletableOnSubscribe
import com.xiaopeng.xposed.speed.volume.xposed.logger.LoggerKoin
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.IXposedHookLoadPackageCatching
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.XCMethodHookWrapper
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.XposedHelpersWrapper
import de.robv.android.xposed.callbacks.XC_LoadPackage
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import io.reactivex.rxjava3.observers.DisposableCompletableObserver
import io.reactivex.rxjava3.schedulers.Schedulers
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.concurrent.Executors

class XposedMain @Keep constructor() : IXposedHookLoadPackageCatching {

    override fun handleLoadPackageCatching(loadPackageParam: XC_LoadPackage.LoadPackageParam) {
        XposedHelpersWrapper.findAndHookMethod(clazz = Application::class.java, methodName = "onCreate", XposedCallbackApplicationOnCreate(mLoadPackageParam = loadPackageParam))
    }

    private class XposedCallbackApplicationOnCreate(private val mLoadPackageParam: XC_LoadPackage.LoadPackageParam) : XCMethodHookWrapper(), KoinComponent {

        private val mLoggerManager: ILoggerManager by inject()

        override fun beforeHookedMethodCatching(methodHookParam: MethodHookParam) {
            super.beforeHookedMethodCatching(methodHookParam)
            val application = methodHookParam.thisObject as Application
            onApplicationOnCreate(application)
        }

        private fun onApplicationOnCreate(application: Application) {
            val module: CompletableOnSubscribe? = when (mLoadPackageParam.packageName) {
                "com.android.car"           -> CarServiceApplicationOnCreateCompletableOnSubscribe
                "com.xiaopeng.instrument"   -> InstrumentApplicationOnCreateCompletableOnSubscribe
                "com.xiaopeng.car.settings" -> SettingsApplicationOnCreateCompletableOnSubscribe
                else                        -> null
            }

            if (module == null) {
                return
            }

            initKoin(application)

            mLoggerManager.init()
                .subscribeOn(Schedulers.io())
                .andThen(Completable.create(module))
                .subscribe(ModuleLoadCompletableObserver())
        }

        private fun initKoin(application: Application) {
            val mKoinCommonModule: Module = module {
                // @formatter:off
                single           { mLoadPackageParam }
                single<Gson    > { GsonBuilder().excludeFieldsWithoutExposeAnnotation().serializeNulls().create() }
                single<Handler > { Handler(Looper.getMainLooper()) }
                single<EventBus> { AsyncEventBus(Executors.newCachedThreadPool(), mGuavaAsyncEventBusSubscriberExceptionHandler) }
                single<Long>     { BuildConfig.APPLICATION_ID.hashCode().toUInt().toLong() }
                // @formatter:on
            }

            val mKoinModuleManager: Module = module {
                // @formatter:off
                single<ILoggerManager        > { ImplLoggerManager       ()  }
                // @formatter:on
            }

            startKoin {
                logger(logger = LoggerKoin)
                androidContext(androidContext = application)
                modules(listOf(mKoinCommonModule, mKoinModuleManager))
            }
        }

        private val mGuavaAsyncEventBusSubscriberExceptionHandler: SubscriberExceptionHandler = SubscriberExceptionHandler { throwable: Throwable, context: SubscriberExceptionContext ->
            mLogger.error("Application:mGuavaAsyncEventBusSubscriberExceptionHandler method={}", context.subscriberMethod, throwable)
        }

        private class ModuleLoadCompletableObserver : DisposableCompletableObserver(), KoinComponent {

            private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

            override fun onStart() {
                super.onStart()
            }

            override fun onComplete() {
                mLogger.info("XposedHookApplicationOnCreate =========================[START]=========================")
                mLogger.info("XposedHookApplicationOnCreate versionName={}, versionCode={}", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
            }

            override fun onError(e: Throwable) {
                mLogger.error("XposedHookApplicationOnCreate =========================[ERROR]=========================")
                mLogger.error("XposedHookApplicationOnCreate:onError", e)
            }
        }

    }


}
