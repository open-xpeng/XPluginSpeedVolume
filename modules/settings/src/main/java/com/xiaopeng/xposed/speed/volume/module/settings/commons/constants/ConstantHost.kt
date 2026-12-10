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

package com.xiaopeng.xposed.speed.volume.module.settings.commons.constants

/**
 * 宿主（`com.xiaopeng.car.settings`）侧跨进程契约常量。
 *
 * 仅收录被多处引用、或需要与其它进程/模块保持一致的取值；
 * 只用一次的类名、资源名直接写在调用处，不在此集中。
 */
internal object ConstantHost {

    /**
     * 补偿档位持久化 key，与 CarService 侧 `SdvcLevelMonitorCompletableOnSubscribe` 共用。
     *
     * 写入 `Settings.Global` 后由 CarService 进程的 ContentObserver 感知，无需额外 IPC。
     */
    const val SETTINGS_GLOBAL_KEY_LEVEL = "xplugin_sdvc_level"

}
