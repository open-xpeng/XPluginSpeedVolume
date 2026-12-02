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
 * 音量随速补偿表（SNDST-01-07 4.2）。
 *
 * 按车速、补偿档位与车速变化方向给出补偿量，表中数值单位为 dB，查询结果换算为毫贝返回
 * （1 dB = 100 mB，与 AAOS 硬件增益单位一致）。
 *
 * 本类仅负责查表；方向判定与 5 km/h 迟滞带由 [com.xiaopeng.xposed.speed.volume.module.service.managers.SdvcGainManager] 负责。
 */
internal class SdvcCompensationTable {

    /** 车速换算为表格行号：按 5 km/h 向下取整，上限 200 km/h。 */
    fun bandOf(speedKmh: Float): Int {
        val band = (speedKmh / BAND_KMH).toInt()
        return band.coerceIn(0, MAX_BAND)
    }

    /** 车速上升跨行时取值，单位毫贝。 */
    fun upMb(level: SdvcCompensationLevel, band: Int): Int {
        return upGainsDbOf(level)[band] * MB_PER_DB
    }

    /** 车速下降跨行时取值，单位毫贝。 */
    fun downMb(level: SdvcCompensationLevel, band: Int): Int {
        return downGainsDbOf(level)[band] * MB_PER_DB
    }

    private fun upGainsDbOf(level: SdvcCompensationLevel): IntArray {
        return when (level) {
            SdvcCompensationLevel.OFF    -> OFF_GAINS_DB
            SdvcCompensationLevel.LOW    -> LOW_UP_DB
            SdvcCompensationLevel.MEDIUM -> MEDIUM_UP_DB
            SdvcCompensationLevel.HIGH   -> HIGH_UP_DB
        }
    }

    private fun downGainsDbOf(level: SdvcCompensationLevel): IntArray {
        return when (level) {
            SdvcCompensationLevel.OFF    -> OFF_GAINS_DB
            SdvcCompensationLevel.LOW    -> LOW_DOWN_DB
            SdvcCompensationLevel.MEDIUM -> MEDIUM_DOWN_DB
            SdvcCompensationLevel.HIGH   -> HIGH_DOWN_DB
        }
    }

    private companion object {

        private const val BAND_KMH = 5f
        private const val MAX_BAND = 40
        private const val MB_PER_DB = 100

        /** 关闭：不补偿，补偿量恒为 0 dB。 */
        private val OFF_GAINS_DB = IntArray(MAX_BAND + 1)

        /** 低档最大补偿 5 dB。 */
        private val LOW_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0, 0, 0,              // 0 ~ 25
            1, 1, 1, 1, 1, 1, 1, 1,        // 30 ~ 65
            2, 2, 2, 2, 2, 2, 2, 2,        // 70 ~ 105
            3, 3, 3, 3, 3, 3, 3, 3,        // 110 ~ 145
            4, 4, 4, 4, 4, 4, 4, 4,        // 150 ~ 185
            5, 5, 5,                       // 190 ~ 200
        )

        private val LOW_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0, 0, 0,                 // 0 ~ 20
            1, 1, 1, 1, 1, 1, 1, 1,        // 25 ~ 60
            2, 2, 2, 2, 2, 2, 2, 2,        // 65 ~ 100
            3, 3, 3, 3, 3, 3, 3, 3,        // 105 ~ 140
            4, 4, 4, 4, 4, 4, 4,           // 145 ~ 180
            5, 5, 5, 5, 5,                 // 185 ~ 200
        )

        /** 中档最大补偿 11 dB。 */
        private val MEDIUM_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0,                    // 0 ~ 15
            1, 1, 1,                       // 20 ~ 30
            2, 2, 2,                       // 35 ~ 45
            3, 3, 3,                       // 50 ~ 60
            4, 4, 4,                       // 65 ~ 75
            5, 5, 5,                       // 80 ~ 90
            6, 6, 6, 6,                    // 95 ~ 110
            7, 7, 7, 7,                    // 115 ~ 130
            8, 8, 8, 8,                    // 135 ~ 150
            9, 9, 9, 9,                    // 155 ~ 170
            10, 10, 10, 10,                // 175 ~ 190
            11, 11,                        // 195 ~ 200
        )

        private val MEDIUM_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0,                       // 0 ~ 10
            1, 1, 1,                       // 15 ~ 25
            2, 2, 2,                       // 30 ~ 40
            3, 3, 3,                       // 45 ~ 55
            4, 4, 4,                       // 60 ~ 70
            5, 5, 5,                       // 75 ~ 85
            6, 6, 6, 6,                    // 90 ~ 105
            7, 7, 7, 7,                    // 110 ~ 125
            8, 8, 8, 8,                    // 130 ~ 145
            9, 9, 9, 9,                    // 150 ~ 165
            10, 10, 10, 10,                // 170 ~ 185
            11, 11, 11,                    // 190 ~ 200
        )

        /** 高档最大补偿 15 dB。 */
        private val HIGH_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0,                    // 0 ~ 15
            1, 1,                          // 20 ~ 25
            2, 2,                          // 30 ~ 35
            3, 3,                          // 40 ~ 45
            4, 4,                          // 50 ~ 55
            5, 5,                          // 60 ~ 65
            6, 6, 6,                       // 70 ~ 80
            7, 7,                          // 85 ~ 90
            8, 8,                          // 95 ~ 100
            9, 9,                          // 105 ~ 110
            10, 10, 10,                    // 115 ~ 125
            11, 11, 11,                    // 130 ~ 140
            12, 12, 12,                    // 145 ~ 155
            13, 13, 13,                    // 160 ~ 170
            14, 14, 14, 14,                // 175 ~ 190
            15, 15,                        // 195 ~ 200
        )

        private val HIGH_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0,                       // 0 ~ 10
            1, 1,                          // 15 ~ 20
            2, 2,                          // 25 ~ 30
            3, 3,                          // 35 ~ 40
            4, 4,                          // 45 ~ 50
            5, 5,                          // 55 ~ 60
            6, 6, 6,                       // 65 ~ 75
            7, 7,                          // 80 ~ 85
            8, 8,                          // 90 ~ 95
            9, 9,                          // 100 ~ 105
            10, 10, 10,                    // 110 ~ 120
            11, 11, 11,                    // 125 ~ 135
            12, 12, 12,                    // 140 ~ 150
            13, 13, 13,                    // 155 ~ 165
            14, 14, 14, 14,                // 170 ~ 185
            15, 15, 15,                    // 190 ~ 200
        )

    }

}
