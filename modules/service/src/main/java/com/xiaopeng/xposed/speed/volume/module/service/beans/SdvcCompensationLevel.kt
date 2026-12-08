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

/**
 * 音量随速补偿档位。
 *
 * @param value 持久化到 Settings.Global 的整型值，不要依赖 [name]（会被混淆改名）。
 */
internal enum class SdvcCompensationLevel(val value: Int) {

    OFF(value = 0),
    LOW(value = 1),
    MEDIUM(value = 2),
    HIGH(value = 3);

    companion object {

        fun from(value: String, onFail: Int = 0): SdvcCompensationLevel {
            return from(value = value.toIntOrNull() ?: onFail)
        }

        fun from(value: Int): SdvcCompensationLevel {
            return SdvcCompensationLevel.entries.firstOrNull { it.value == value }
                   ?: MEDIUM
        }

    }

}
