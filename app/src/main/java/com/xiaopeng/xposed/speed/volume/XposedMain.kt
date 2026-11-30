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
import de.robv.android.xposed.callbacks.XC_LoadPackage
import com.xiaopeng.xposed.speed.volume.managers.IDexKitManager
import com.xiaopeng.xposed.speed.volume.managers.ILoggerManager
import com.xiaopeng.xposed.speed.volume.managers.IRuntimeManager
import com.xiaopeng.xposed.speed.volume.managers.impls.ImplDexKitManager
import com.xiaopeng.xposed.speed.volume.managers.impls.ImplLoggerManager
import com.xiaopeng.xposed.speed.volume.managers.impls.ImplRuntimeManager
import com.xiaopeng.xposed.speed.volume.xposed.logger.LoggerKoin
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.IXposedHookLoadPackageCatching
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.XCMethodHookWrapper
import com.xiaopeng.xposed.speed.volume.xposed.wrappers.XposedHelpersWrapper
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.observers.DisposableCompletableObserver
import io.reactivex.rxjava3.schedulers.Schedulers
import org.koin.android.ext.koin.androidContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.concurrent.Executors

class XposedMain @Keep constructor() : IXposedHookLoadPackageCatching, KoinComponent {

    override fun handleLoadPackageCatching(loadPackageParam: XC_LoadPackage.LoadPackageParam) {
        XposedHelpersWrapper.findAndHookMethod(clazz = Application::class.java, methodName = "onCreate", XposedCallbackApplicationOnCreate(mLoadPackageParam = loadPackageParam))
    }

    private class XposedCallbackApplicationOnCreate(private val mLoadPackageParam: XC_LoadPackage.LoadPackageParam) : XCMethodHookWrapper(), KoinComponent {

        private val mDexKitManager: IDexKitManager by inject()
        private val mLoggerManager: ILoggerManager by inject()

        override fun beforeHookedMethodCatching(methodHookParam: MethodHookParam) {
            super.beforeHookedMethodCatching(methodHookParam)
            val application = methodHookParam.thisObject as Application
            onApplicationOnCreate(application)
        }

        private fun onApplicationOnCreate(application: Application) {
            if (mLoadPackageParam.processName != "com.tencent.mm") {
                return
            }

            initKoin(application)
            printLogger()

            val moduleCompletableArray: Array<Completable> = arrayOf(
//                Completable.create(ChatRoomMemberDecreaseCompletable),
//                Completable.create(ChatRoomMessageRevokeCompletable),
//                Completable.create(ChatRoomMessageTimeCompletable),
//                Completable.create(DatabaseMessageInsertedCompletable),
//                Completable.create(FullScreenIntentPermissionCompletable),
//                Completable.create(MultiTalkBannerInCallCompletable),
            )

            mLoggerManager.init()
                .subscribeOn(Schedulers.io())
                .andThen(mDexKitManager.init())
                .andThen(Completable.mergeArrayDelayError(*moduleCompletableArray))
                .subscribe(ModuleLoadCompletableObserver())
        }

        private fun initKoin(application: Application) {
            val mKoinCommonModule: Module = module {
                // @formatter:off
                single           { mLoadPackageParam }
                single<Gson    > { GsonBuilder().excludeFieldsWithoutExposeAnnotation().serializeNulls().create() }
                single<Handler > { Handler(Looper.getMainLooper()) }
                single<EventBus> { AsyncEventBus(Executors.newCachedThreadPool(), mGuavaAsyncEventBusSubscriberExceptionHandler) }
                single<Long>     { application.packageName.hashCode().toUInt().toLong() }
                // @formatter:on
            }

            val mKoinModuleManager: Module = module {
                // @formatter:off
                single<ILoggerManager        > { ImplLoggerManager       ()  }
                single<IRuntimeManager       > { ImplRuntimeManager      ()  }
                single<IDexKitManager        > { ImplDexKitManager       ()  }
                // @formatter:on
            }

            startKoin {
                logger(logger = LoggerKoin)
                androidContext(androidContext = application)
                modules(listOf(mKoinCommonModule, mKoinModuleManager))
            }
        }

        private fun printLogger() {
        }

        private val mGuavaAsyncEventBusSubscriberExceptionHandler: SubscriberExceptionHandler = SubscriberExceptionHandler { throwable: Throwable, context: SubscriberExceptionContext ->
            mLogger.error("Application:mGuavaAsyncEventBusSubscriberExceptionHandler method={}", context.subscriberMethod, throwable)
        }

        private class ModuleLoadCompletableObserver : DisposableCompletableObserver(), KoinComponent {

            private val mRuntimeManager: IRuntimeManager by inject()
            private val mLoadPackageParam: XC_LoadPackage.LoadPackageParam by inject()

            private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

            override fun onStart() {
                super.onStart()
            }

            override fun onComplete() {
                mLogger.info("XposedHookApplicationOnCreate =========================[START]=========================")
                mLogger.info("XposedHookApplicationOnCreate versionName={}, versionCode={}, process={}", mRuntimeManager.wechatVersionName, mRuntimeManager.wechatVersionCode, mLoadPackageParam.processName)
            }

            override fun onError(e: Throwable) {
                mLogger.error("XposedHookApplicationOnCreate =========================[ERROR]=========================")
                mLogger.error("XposedHookApplicationOnCreate:onError", e)
            }
        }


    }


}
