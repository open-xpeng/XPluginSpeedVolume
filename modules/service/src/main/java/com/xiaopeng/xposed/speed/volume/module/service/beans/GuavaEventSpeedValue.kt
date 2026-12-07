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

package com.xiaopeng.xposed.speed.volume.module.service.beans

import com.google.common.collect.EvictingQueue
import com.google.common.eventbus.EventBus
import org.koin.core.component.KoinComponent

data class GuavaEventSpeedValue(val value: Float) {

    class Delegate(private val mEventBus: EventBus) : KoinComponent {

        private val mRecordList: EvictingQueue<GuavaEventSpeedValue> = EvictingQueue.create(10)
        private var mCacheValue: GuavaEventSpeedValue = GuavaEventSpeedValue(value = Float.NaN)

        val record: Collection<GuavaEventSpeedValue> = mRecordList

        operator fun getValue(thisRef: Any?, property: Any?): GuavaEventSpeedValue {
            return mCacheValue
        }

        operator fun setValue(thisRef: Any?, property: Any?, value: GuavaEventSpeedValue) {
            mCacheValue = value
            mRecordList.add(value)
            mEventBus.post(value)
        }

    }


}
