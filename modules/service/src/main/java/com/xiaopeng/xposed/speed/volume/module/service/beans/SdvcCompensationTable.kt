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
 * 音量随速补偿表，按档位与升降方向给出各车速分带的补偿量。
 *
 * 表内单位为 dB，查询时换算成毫贝（1 dB = 100 mB）。
 * 行号换算与迟滞判定由 [com.xiaopeng.xposed.speed.volume.module.service.managers.SdvcGainManager] 负责。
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

        /** 低档补偿曲线，200 km/h 处最大 8 dB。 */
        private val LOW_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0, 0, 0,              // 0 ~ 25
            1, 1, 1, 1, 1, 1,              // 30 ~ 55
            2, 2, 2, 2, 2,                 // 60 ~ 80
            3, 3, 3, 3, 3, 3,              // 85 ~ 110
            4, 4, 4, 4, 4, 4,              // 115 ~ 140
            5, 5, 5, 5, 5, 5,              // 145 ~ 170
            6, 6, 6,                       // 175 ~ 185
            7, 7,                          // 190 ~ 195
            8,                             // 200
        )

        private val LOW_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0, 0, 0,                 // 0 ~ 20
            1, 1, 1, 1, 1,                 // 25 ~ 45
            2, 2, 2, 2, 2,                 // 50 ~ 70
            3, 3, 3, 3, 3, 3,              // 75 ~ 100
            4, 4, 4, 4, 4, 4,              // 105 ~ 130
            5, 5, 5, 5, 5, 5,              // 135 ~ 160
            6, 6, 6, 6,                    // 165 ~ 180
            7, 7, 7, 7,                    // 185 ~ 200
        )

        /** 中档补偿曲线，200 km/h 处最大 12 dB；媒体总线余量约 +6 dB，超出部分会被钳制。 */
        private val MEDIUM_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0,                    // 0 ~ 15
            1, 1, 1,                       // 20 ~ 30
            2, 2, 2,                       // 35 ~ 45
            3, 4, 6,                       // 50 ~ 60
            6, 6, 6,                       // 65 ~ 75
            7, 7, 7,                       // 80 ~ 90
            8, 8, 8, 8,                    // 95 ~ 110
            8, 8, 8, 8,                    // 115 ~ 130
            9, 9, 9, 9,                    // 135 ~ 150
            10, 10, 10, 10,                // 155 ~ 170
            11, 11, 11, 11,                // 175 ~ 190
            12, 12,                        // 195 ~ 200
        )

        private val MEDIUM_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0,                       // 0 ~ 10
            1, 1, 1,                       // 15 ~ 25
            2, 2, 2,                       // 30 ~ 40
            3, 3, 4,                       // 45 ~ 55
            5, 5, 6,                       // 60 ~ 70
            6, 6, 7,                       // 75 ~ 85
            7, 7, 8, 8,                    // 90 ~ 105
            8, 8, 9, 9,                    // 110 ~ 125
            9, 9, 9, 10,                   // 130 ~ 145
            10, 10, 10, 11,                // 150 ~ 165
            11, 11, 11, 12,                // 170 ~ 185
            12, 12, 12,                    // 190 ~ 200
        )

        /** 高档补偿曲线，200 km/h 处最大 18 dB。 */
        private val HIGH_UP_DB: IntArray = intArrayOf(
            0, 0, 0, 0,                    // 0 ~ 15
            1, 2,                          // 20 ~ 25
            3, 3,                          // 30 ~ 35
            4, 5,                          // 40 ~ 45
            6, 7,                          // 50 ~ 55
            9, 9,                          // 60 ~ 65
            10, 10, 10,                    // 70 ~ 80
            11, 12,                        // 85 ~ 90
            12, 13,                        // 95 ~ 100
            13, 13,                        // 105 ~ 110
            14, 14, 14,                    // 115 ~ 125
            15, 15, 15,                    // 130 ~ 140
            16, 16, 16,                    // 145 ~ 155
            16, 17, 17,                    // 160 ~ 170
            17, 17, 17, 18,                // 175 ~ 190
            18, 18,                        // 195 ~ 200
        )

        private val HIGH_DOWN_DB: IntArray = intArrayOf(
            0, 0, 0,                       // 0 ~ 10
            1, 2,                          // 15 ~ 20
            2, 3,                          // 25 ~ 30
            4, 4,                          // 35 ~ 40
            5, 6,                          // 45 ~ 50
            7, 8,                          // 55 ~ 60
            9, 9, 10,                      // 65 ~ 75
            10, 11,                        // 80 ~ 85
            11, 12,                        // 90 ~ 95
            12, 13,                        // 100 ~ 105
            13, 14, 14,                    // 110 ~ 120
            15, 15, 15,                    // 125 ~ 135
            16, 16, 16,                    // 140 ~ 150
            16, 17, 17,                    // 155 ~ 165
            17, 18, 18, 18,                // 170 ~ 185
            18, 18, 18,                    // 190 ~ 200
        )

    }

}
