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

import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSdvcLevel
import com.xiaopeng.xposed.speed.volume.module.service.beans.GuavaEventSpeedValue
import com.xiaopeng.xposed.speed.volume.module.service.managers.ISdvcGainManager
import com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc.SdvcGainManagerSpeedChanged
import com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc.SdvcGainManagerInit
import com.xiaopeng.xposed.speed.volume.module.service.managers.impls.sdvc.SdvcGainManagerLevelChanged
import io.reactivex.rxjava3.core.CompletableOnSubscribe
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.locks.ReentrantLock

internal class ImplSdvcGainManager : ISdvcGainManager {

    override val lock: ReentrantLock = ReentrantLock()

    override fun init(): CompletableOnSubscribe {
        return SdvcGainManagerInit()
    }

    override fun onSpeedChanged(value: GuavaEventSpeedValue) {
        SdvcGainManagerSpeedChanged(speed = value)
    }

    override fun onLevelChanged(value: GuavaEventSdvcLevel) {
        SdvcGainManagerLevelChanged(level = value)
    }

}
