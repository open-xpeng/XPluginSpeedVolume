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

package com.xiaopeng.xposed.speed.volume.module.settings.commons.extensions

import android.content.Context
import org.slf4j.Logger
import org.slf4j.LoggerFactory

private val mLogger: Logger = LoggerFactory.getLogger("ExtensionContext")

/**
 * 按名字解析宿主（com.xiaopeng.car.settings）资源 ID。
 *
 * 本模块以 `compileOnly` 方式引用 `io.github.xpeng:xui`，运行期加载的是宿主自带的
 * `com.xiaopeng.xui.*` 与 `com.xiaopeng.xpui.R`，资源 ID 与编译期 AAR 并不一致，
 * 因此所有宿主资源（id / layout / drawable / dimen / style）都必须在运行期按名字解析，
 * 禁止直接引用本模块编译期 R。
 */
private fun getIdentifier(context: Context, name: String, type: String): Int {
    val identifier = context.resources.getIdentifier(name, type, context.packageName)
    if (identifier == 0) {
        mLogger.warn("ExtensionContext:getIdentifier not found type={}, name={}", type, name)
    }
    return identifier
}

fun Context.findHostId(name: String): Int {
    return getIdentifier(this, name, "id")
}

fun Context.findHostLayout(name: String): Int {
    return getIdentifier(this, name, "layout")
}

fun Context.findHostDrawable(name: String): Int {
    return getIdentifier(this, name, "drawable")
}

fun Context.findHostStyle(name: String): Int {
    return getIdentifier(this, name, "style")
}

/**
 * 返回宿主 dimen 的像素值。
 *
 * 解析失败时返回 [fallbackPx]，同时打 error 日志 —— 尺寸缺失会让注入视图直接塌陷，不能静默。
 */
fun Context.findHostDimen(name: String, fallbackPx: Int = 0): Int {
    val identifier = getIdentifier(this, name, "dimen")
    if (identifier == 0) {
        mLogger.error("ExtensionContext:findHostDimen fallback to {}px, name={}", fallbackPx, name)
        return fallbackPx
    }
    return resources.getDimensionPixelSize(identifier)
}
