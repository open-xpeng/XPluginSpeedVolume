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

package com.xiaopeng.xposed.speed.volume.module.service.managers

import android.car.Car
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import org.joor.Reflect

/**
 * 进程内共享运行时状态。
 */
internal interface IRuntimeManager {

    /**
     * 当前车速
     */
    var speed: GuavaEventSpeedValue
    val speedRecordList: Collection<GuavaEventSpeedValue>

    /**
     * 当前补偿档位
     */
    var level: GuavaEventSdvcLevel

    /**
     * 当前随速补偿量，单位毫贝（mB）
     */
    var gainOffsetMb: Int

    /**
     * 当前车内所有音量分组
     */
    val audioVolumeGroups: MutableList<Reflect>

    val car: Car

}
