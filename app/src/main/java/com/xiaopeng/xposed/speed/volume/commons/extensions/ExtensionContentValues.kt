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

package com.xiaopeng.xposed.speed.volume.commons.extensions

import android.content.ContentValues

fun ContentValues.getAsStringOrDefault(key: String, defaultValue: String? = null): String? {
    val value = getAsString(key)
    return value ?: defaultValue
}

fun ContentValues.getAsByteArrayOrDefault(key: String, defaultValue: ByteArray? = null): ByteArray? {
    val value = getAsByteArray(key)
    return value ?: defaultValue
}

fun ContentValues.getAsBooleanOrDefault(key: String, defaultValue: Boolean): Boolean {
    val value = getAsBoolean(key)
    return value ?: defaultValue
}

fun ContentValues.getAsByteOrDefault(key: String, defaultValue: Byte): Byte {
    val value = getAsByte(key)
    return value ?: defaultValue
}

fun ContentValues.getAsShortOrDefault(key: String, defaultValue: Short): Short {
    val value = getAsShort(key)
    return value ?: defaultValue
}

fun ContentValues.getAsIntOrDefault(key: String, defaultValue: Int): Int {
    val value = getAsInteger(key)
    return value ?: defaultValue
}

fun ContentValues.getAsLongOrDefault(key: String, defaultValue: Long): Long {
    val value = getAsLong(key)
    return value ?: defaultValue
}

fun ContentValues.getAsFloatOrDefault(key: String, defaultValue: Float): Float {
    val value = getAsFloat(key)
    return value ?: defaultValue
}

fun ContentValues.getAsDoubleOrDefault(key: String, defaultValue: Double): Double {
    val value = getAsDouble(key)
    return value ?: defaultValue
}

