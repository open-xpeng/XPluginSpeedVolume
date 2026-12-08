package com.xiaopeng.xposed.speed.volume.module.service.beans

import com.google.common.eventbus.EventBus
import org.koin.core.component.KoinComponent

internal data class GuavaEventSdvcLevel(val value: SdvcCompensationLevel) {

    class Delegate(private val mEventBus: EventBus) : KoinComponent {

        private var mCacheValue: GuavaEventSdvcLevel = GuavaEventSdvcLevel(value = SdvcCompensationLevel.OFF)

        operator fun getValue(thisRef: Any?, property: Any?): GuavaEventSdvcLevel {
            return mCacheValue
        }

        operator fun setValue(thisRef: Any?, property: Any?, value: GuavaEventSdvcLevel) {
            mCacheValue = value
            mEventBus.post(value)
        }

    }


}
