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

import android.car.hardware.property.CarPropertyEvent
import android.content.Context
import android.hardware.automotive.vehicle.V2_0.VehicleProperty
import com.google.common.eventbus.EventBus
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventVehicleSpeed
import com.xiaopeng.xposed.speed.volume.module.service.commons.XC_MethodHookSafe
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import io.reactivex.rxjava3.core.CompletableEmitter
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.math.roundToInt

/**
 * 车速来源：`com.android.car.CarPropertyService#onPropertyChange(List<CarPropertyEvent>)`。
 *
 * 这是 VHAL 属性事件在 CarService 进程内的唯一汇聚点，与具体是哪个属性无关，
 * 因此不依赖 `CarDrivingStateService` 是否订阅了车速：本车 VHAL 没有实现标准属性
 * `PERF_VEHICLE_SPEED`，车速只以厂商属性 `VCU_RAW_CAR_SPEED` 的形式出现，
 * 挂在 `CarDrivingStateService#handlePropertyEvent` 上永远不会命中。
 *
 * 该方法承载全部属性的高频事件，回调内只做一次 ID 比较，
 * 命中车速后才投递事件与打日志。
 *
 * # 模拟车速入口
 *
 * 实车上无法为了验证补偿而去跑 60 km/h，也不应往 VHAL 注入假的整车车速
 * （`VCU_RAW_CAR_SPEED` 会被驾驶状态、UX 限制等多处订阅，注入存在实际风险）。
 *
 * 因此额外提供一条模拟通路：写入 `Settings.Global` 的 `debug_xplugin_sdvc_speed_kmh`
 * 即视为收到一条同等车速的 VHAL 事件，走**完全相同的下游通路**
 * （`currentSpeedRaw` → EventBus → `SdvcGainManager` → 增益重放）。
 *
 * 该通路的实现位于 `src/debug` 源集，装配在 [CarServiceApplicationOnCreateCompletableOnSubscribe]
 * 的 Hook 安装链中；release 变体的实现为空的 `subscribe`，R8 会连同调用点一并消除。
 */
internal object CarPropertyServiceCompletableOnSubscribe : CompletableOnSubscribe, KoinComponent {

    private val mLogger: Logger = LoggerFactory.getLogger(this.javaClass.simpleName)

    private val mAppContext: Context by inject()
    private val mRuntimeManager: IRuntimeManager by inject()
    private val mEventBus: EventBus by inject()

    private var mHookHandle: XC_MethodHook.Unhook? = null

    private var mLastLoggedSpeedKmh = -1

    private var mSpeedSourceLogged = false

    /**
     * 非车速事件计数，仅用于对 `no speed event` 日志限频。
     *
     * `onPropertyChange` 是全 VHAL 属性的汇聚点，5Hz 的开关/空调/胎压事件都会进来，
     * 未过滤时 30 秒可刷出 3000+ 行，把真正的车速与补偿日志淹没。
     */
    private var mMissCount = 0L

    override fun subscribe(emitter: CompletableEmitter) {
        if (mHookHandle != null) {
            emitter.onComplete()
            return
        }

        // 注入签名由 dex 确认：onPropertyChange(Ljava/util/List;)V，仅此一个重载，故使用精确 hook
        mHookHandle = XposedHelpers.findAndHookMethod("com.android.car.CarPropertyService", mAppContext.classLoader, "onPropertyChange", List::class.java, mOnPropertyChangeHook)
        mLogger.info("CarPropertyServiceCompletableOnSubscribe:onPropertyChange hooked")
        emitter.onComplete()
    }

    /**
     * 统一的车速事件出口，供 VHAL 回调与模拟入口共用。
     *
     * 两条来源走完全相同的下游流程，保证模拟验证到的行为与实车行为一致。
     */
    fun onSpeedEvent(speedKmh: Float) {
        // 车机侧该属性即以 km/h 下发（依据见类注释），此处不做换算
        mRuntimeManager.currentSpeedRaw = speedKmh

        // 经事件总线投递，补偿逻辑异常不影响本回调
        mEventBus.post(GuavaEventVehicleSpeed(speed = speedKmh))
    }

    private val mOnPropertyChangeHook: XC_MethodHookSafe = object : XC_MethodHookSafe() {

        override fun beforeHookedMethodCatching(param: MethodHookParam) {
            // 签名已由精确 Hook 定死：onPropertyChange(Ljava/util/List;)V，参数必为 List<CarPropertyEvent>
            @Suppress("UNCHECKED_CAST")
            val events = param.args[0] as List<CarPropertyEvent>

            // 在一次回调内直接定位车速事件，避免遍历全部属性
            val speedEvent = events.firstOrNull { it.carPropertyValue.propertyId == VehicleProperty.VCU_RAW_CAR_SPEED }
            if (speedEvent == null) {
                // 每 MISS_LOG_INTERVAL 次才打一条，保留存活探测能力又不刷屏
                mMissCount++
                if (mMissCount % MISS_LOG_INTERVAL == 1L) {
                    mLogger.debug("CarPropertyServiceCompletableOnSubscribe:no speed event size={} missCount={}", events.size, mMissCount)
                }
                return
            }

            val rawSpeed = speedEvent.carPropertyValue.value as Float
            onSpeedEvent(rawSpeed)

            if (!mSpeedSourceLogged) {
                mSpeedSourceLogged = true
                mLogger.info("CarPropertyServiceCompletableOnSubscribe:speed source=VCU_RAW_CAR_SPEED")
            }

            // 按整单位限频，避开高频车速刷屏
            val roundedSpeed = rawSpeed.roundToInt()
            if (roundedSpeed == mLastLoggedSpeedKmh) {
                return
            }
            mLastLoggedSpeedKmh = roundedSpeed
            // raw 为该属性原样下发的数值，kmh 为用于查表的车速；本车 VHAL 直接下发 km/h，二者相等
            mLogger.info("CarPropertyServiceCompletableOnSubscribe:speed raw={} kmh={}", rawSpeed, rawSpeed)
        }
    }

    /** 非车速事件日志的限频间隔，沿用 5Hz 上报频率约等于 200 秒一条。 */
    private const val MISS_LOG_INTERVAL = 1000L

}
