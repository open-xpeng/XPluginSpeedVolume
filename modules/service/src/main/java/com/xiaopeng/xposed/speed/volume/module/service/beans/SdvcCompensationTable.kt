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
 */
internal object SdvcCompensationTable {

    data class Item(val up: Int, val down: Int)

    data class Config(
        // @formatter:off
        val low   : Item,
        val medium: Item,
        val high  : Item,
        // @formatter:on
    )

    val config: Map<Int, Config> = mapOf(
        // @formatter:off
        0   to Config(low = Item(up = 0, down = 0), medium = Item(up =  0, down =  0), high = Item(up =  0, down =  0)),
        5   to Config(low = Item(up = 0, down = 0), medium = Item(up =  0, down =  0), high = Item(up =  0, down =  0)),
        10  to Config(low = Item(up = 0, down = 0), medium = Item(up =  0, down =  0), high = Item(up =  0, down =  0)),
        15  to Config(low = Item(up = 0, down = 0), medium = Item(up =  0, down =  1), high = Item(up =  0, down =  1)),
        20  to Config(low = Item(up = 0, down = 0), medium = Item(up =  1, down =  1), high = Item(up =  1, down =  1)),
        25  to Config(low = Item(up = 0, down = 1), medium = Item(up =  1, down =  1), high = Item(up =  1, down =  2)),
        30  to Config(low = Item(up = 1, down = 1), medium = Item(up =  1, down =  2), high = Item(up =  2, down =  2)),
        35  to Config(low = Item(up = 1, down = 1), medium = Item(up =  2, down =  2), high = Item(up =  2, down =  3)),
        40  to Config(low = Item(up = 1, down = 1), medium = Item(up =  2, down =  2), high = Item(up =  3, down =  3)),
        45  to Config(low = Item(up = 1, down = 1), medium = Item(up =  2, down =  3), high = Item(up =  3, down =  4)),
        50  to Config(low = Item(up = 1, down = 1), medium = Item(up =  3, down =  3), high = Item(up =  4, down =  4)),
        55  to Config(low = Item(up = 1, down = 1), medium = Item(up =  3, down =  3), high = Item(up =  4, down =  5)),
        60  to Config(low = Item(up = 1, down = 1), medium = Item(up =  3, down =  4), high = Item(up =  5, down =  5)),
        65  to Config(low = Item(up = 1, down = 2), medium = Item(up =  4, down =  4), high = Item(up =  5, down =  6)),
        70  to Config(low = Item(up = 2, down = 2), medium = Item(up =  4, down =  4), high = Item(up =  6, down =  6)),
        75  to Config(low = Item(up = 2, down = 2), medium = Item(up =  4, down =  5), high = Item(up =  6, down =  6)),
        80  to Config(low = Item(up = 2, down = 2), medium = Item(up =  5, down =  5), high = Item(up =  6, down =  7)),
        85  to Config(low = Item(up = 2, down = 2), medium = Item(up =  5, down =  5), high = Item(up =  7, down =  7)),
        90  to Config(low = Item(up = 2, down = 2), medium = Item(up =  5, down =  6), high = Item(up =  7, down =  8)),
        95  to Config(low = Item(up = 2, down = 2), medium = Item(up =  6, down =  6), high = Item(up =  8, down =  8)),
        100 to Config(low = Item(up = 2, down = 2), medium = Item(up =  6, down =  6), high = Item(up =  8, down =  9)),
        105 to Config(low = Item(up = 2, down = 3), medium = Item(up =  6, down =  6), high = Item(up =  9, down =  9)),
        110 to Config(low = Item(up = 3, down = 3), medium = Item(up =  6, down =  7), high = Item(up =  9, down = 10)),
        115 to Config(low = Item(up = 3, down = 3), medium = Item(up =  7, down =  7), high = Item(up = 10, down = 10)),
        120 to Config(low = Item(up = 3, down = 3), medium = Item(up =  7, down =  7), high = Item(up = 10, down = 10)),
        125 to Config(low = Item(up = 3, down = 3), medium = Item(up =  7, down =  7), high = Item(up = 10, down = 11)),
        130 to Config(low = Item(up = 3, down = 3), medium = Item(up =  7, down =  8), high = Item(up = 11, down = 11)),
        135 to Config(low = Item(up = 3, down = 3), medium = Item(up =  8, down =  8), high = Item(up = 11, down = 11)),
        140 to Config(low = Item(up = 3, down = 3), medium = Item(up =  8, down =  8), high = Item(up = 11, down = 12)),
        145 to Config(low = Item(up = 3, down = 4), medium = Item(up =  8, down =  8), high = Item(up = 12, down = 12)),
        150 to Config(low = Item(up = 4, down = 4), medium = Item(up =  8, down =  9), high = Item(up = 12, down = 12)),
        155 to Config(low = Item(up = 4, down = 4), medium = Item(up =  9, down =  9), high = Item(up = 12, down = 13)),
        160 to Config(low = Item(up = 4, down = 4), medium = Item(up =  9, down =  9), high = Item(up = 13, down = 13)),
        165 to Config(low = Item(up = 4, down = 4), medium = Item(up =  9, down =  9), high = Item(up = 13, down = 13)),
        170 to Config(low = Item(up = 4, down = 4), medium = Item(up =  9, down = 10), high = Item(up = 13, down = 14)),
        175 to Config(low = Item(up = 4, down = 4), medium = Item(up = 10, down = 10), high = Item(up = 14, down = 14)),
        180 to Config(low = Item(up = 4, down = 4), medium = Item(up = 10, down = 10), high = Item(up = 14, down = 14)),
        185 to Config(low = Item(up = 4, down = 5), medium = Item(up = 10, down = 10), high = Item(up = 14, down = 14)),
        190 to Config(low = Item(up = 5, down = 5), medium = Item(up = 10, down = 11), high = Item(up = 14, down = 15)),
        195 to Config(low = Item(up = 5, down = 5), medium = Item(up = 11, down = 11), high = Item(up = 15, down = 15)),
        200 to Config(low = Item(up = 5, down = 5), medium = Item(up = 11, down = 11), high = Item(up = 15, down = 15)),
        // @formatter:on
    )

}
