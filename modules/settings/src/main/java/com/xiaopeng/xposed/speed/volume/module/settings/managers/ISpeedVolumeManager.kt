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

package com.xiaopeng.xposed.speed.volume.module.settings.managers

/**
 * 随速音量配置读写。
 *
 * 设置进程不缓存任何状态，读写一律直达 `Settings.Global`，保证与 CarService 侧看到的值始终一致。
 */
internal interface ISpeedVolumeManager {

    /**
     * 读取当前补偿档位，取值为 0~3，缺省或异常时回落到 0（关闭）。
     */
    fun getLevel(): Int

    /**
     * 写入补偿档位，超出 0~3 范围的值会被忽略。
     */
    fun setLevel(value: Int)

}
