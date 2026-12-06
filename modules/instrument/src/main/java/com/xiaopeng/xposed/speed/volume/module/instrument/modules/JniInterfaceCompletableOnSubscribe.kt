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

package com.xiaopeng.xposed.speed.volume.module.instrument.modules

import android.content.Context
import com.xiaopeng.xposed.speed.volume.module.instrument.commons.XC_MethodHookSafe
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * 注入点：`com.xiaopeng.cluster.JniInterface#onCommonSpeed(int)`。
 *
 * 这是 native（CAN → JNI）把车速交给 Java 的唯一入口，入参就是仪表盘将要显示的数字：
 * `JniInterface.onCommonSpeed` → `ClusterManager.onSpeed` → `InstrumentViewModel.onSpeed`
 * → `CarSpeedView.setSpeedValue`，Java 侧没有任何单位运算，
 * 单位由资源 `res/values/strings.xml` 的 `car_speed_unit = km/h` 单独提供。
 *
 * 用途：与 CarService 侧 `CarPropertyServiceCompletableOnSubscribe:speed raw=` 按时间戳对齐，
 * 确认 `VCU_RAW_CAR_SPEED` 与真实车速的换算关系（1:1 还是 3.6:1），从而去掉单位上的推断。
 */
internal object JniInterfaceCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    /** 上次打印的仪表盘车速，按整 km/h 限频，避免 JNI 高频回调刷屏。 */
    private var mLastLoggedKmh = Int.MIN_VALUE

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        // findAndHookMethod 在类或方法不存在时抛 NoSuchMethodError（属于 Error），故捕获 Throwable
        val handle = try {
            XposedHelpers.findAndHookMethod(CLASS_JNI_INTERFACE, mAppContext.classLoader, METHOD_ON_COMMON_SPEED, Int::class.java, mOnCommonSpeedHook)
        } catch (e: Throwable) {
            mLogger.error("JniInterfaceCompletableOnSubscribe:onCommonSpeed hook failed", e)
            emitter.onError(e)
            return
        }

        mHookHandle = handle
        mLogger.info("JniInterfaceCompletableOnSubscribe:onCommonSpeed hooked")
        emitter.onComplete()
    }

    private val mOnCommonSpeedHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun beforeHookedMethodCatching(param: MethodHookParam) {
            val kmh = param.args.getOrNull(0) as? Int ?: return
            if (kmh == mLastLoggedKmh) {
                return
            }
            mLastLoggedKmh = kmh
            mLogger.info("JniInterfaceCompletableOnSubscribe:display kmh={}", kmh)
        }
    }

    private const val CLASS_JNI_INTERFACE = "com.xiaopeng.cluster.JniInterface"

    private const val METHOD_ON_COMMON_SPEED = "onCommonSpeed"

}
