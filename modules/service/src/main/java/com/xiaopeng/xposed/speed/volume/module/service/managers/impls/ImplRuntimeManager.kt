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

package com.xiaopeng.xposed.speed.volume.module.service.managers.impls

import android.car.Car
import android.content.Context
import com.google.common.eventbus.EventBus
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.managers.IRuntimeManager
import org.joor.Reflect
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.CopyOnWriteArrayList

internal class ImplRuntimeManager : IRuntimeManager, KoinComponent {

    private val mAppContext: Context by inject()
    private val mGuavaEventBus: EventBus by inject()

    private val mSpeedValueDelegate = GuavaEventSpeedValue.Delegate(mEventBus = mGuavaEventBus)

    override var speed: GuavaEventSpeedValue by mSpeedValueDelegate
    override val speedRecordList: Collection<GuavaEventSpeedValue> = mSpeedValueDelegate.record

    override var level: GuavaEventSdvcLevel by GuavaEventSdvcLevel.Delegate(mEventBus = mGuavaEventBus)

    @Volatile
    override var gainOffsetMb: Int = 0

    override val audioVolumeGroups: MutableList<Reflect> = CopyOnWriteArrayList()

    override val car: Car by lazy {
        Car.createCar(mAppContext)
    }


}
