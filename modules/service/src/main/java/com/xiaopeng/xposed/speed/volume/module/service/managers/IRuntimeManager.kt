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
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.beans.SdvcCompensationLevel

/**
 * 进程内共享运行时状态。
 *
 * 仅承载状态，不包含决策逻辑，以 Koin 单例形式提供给 Hook 与 Manager。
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
    var level: SdvcCompensationLevel

    val car: Car

}
