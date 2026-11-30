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

import android.database.Cursor
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import java.util.LinkedList

internal inline fun <reified T : Any> Cursor.toGsonArrayObject(gson: Gson): List<T> {
    val list: LinkedList<T> = LinkedList()
    if (count <= 0) {
        return list
    }

    this.moveToFirst()
    do {
        val jsonObject = this.toGsonObject()
        val item: T = gson.fromJson(jsonObject, T::class.java)
        list.add(item)
    } while (this.moveToNext())
    return list
}

internal fun Cursor.toGsonArray(): JsonArray {
    val jsonArray = JsonArray()
    if (count <= 0) {
        return jsonArray
    }

    moveToFirst()
    do {
        val jsonObject = this.toGsonObject()
        jsonArray.add(jsonObject)
    } while (this.moveToNext())
    return jsonArray
}

/**
 * 注意：如果出现重复的名字，将仅保留第一次设置的值
 */
internal fun Cursor.toGsonObject(): JsonObject {
    val jsonObject = JsonObject()
    for (i in 0 until columnCount) {
        val columnName = getColumnName(i)
        val columnType = getType(i)
        if (jsonObject.has(columnName)) {
            // val logger = LoggerFactory.getLogger(Cursor::class.java)
            // logger.warn("LOG:Cursor:toGsonObject: 列名重复，已忽略, 名称:{}，老值:{}, 新值:{}", columnName, jsonObject.get(columnName), getString(i))
            continue
        }
        when (columnType) {
            Cursor.FIELD_TYPE_INTEGER -> jsonObject.addProperty(columnName, getLong(i))
            Cursor.FIELD_TYPE_STRING  -> jsonObject.addProperty(columnName, getString(i))
            Cursor.FIELD_TYPE_BLOB    -> jsonObject.add(columnName, getBlob(i).toGsonArray())
            Cursor.FIELD_TYPE_FLOAT   -> jsonObject.addProperty(columnName, getFloat(i))
            Cursor.FIELD_TYPE_NULL    -> jsonObject.add(columnName, JsonNull.INSTANCE)
            else                                       -> jsonObject.addProperty(columnName, getString(i))
        }
    }
    return jsonObject
}

private fun ByteArray.toGsonArray(): JsonArray {
    val jsonArray = JsonArray()
    forEach { value -> jsonArray.add(value.toInt()) }
    return jsonArray
}
