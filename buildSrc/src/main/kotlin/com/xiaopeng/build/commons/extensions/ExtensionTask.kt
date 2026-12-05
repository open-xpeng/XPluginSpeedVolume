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

package com.xiaopeng.build.commons.extensions

/**
 * 从 Kotlin 编译任务名反推 release 变体名，非 release 变体返回 `null`。
 */
internal fun String.toAllatoriReleaseVariantName(): String? {
    if (!startsWith(prefix = "compile")) {
        return null
    }
    if (!endsWith(suffix = "Kotlin")) {
        return null
    }
    val variantName: String = removePrefix(prefix = "compile")
        .removeSuffix(suffix = "Kotlin")
        .replaceFirstChar { char -> char.lowercaseChar() }
    if (!variantName.endsWith(suffix = "release", ignoreCase = true)) {
        return null
    }
    return variantName
}

/**
 * 由变体名推出 Java 编译任务名，例如 `release` 对应 `compileReleaseJavaWithJavac`。
 */
internal fun toAllatoriJavaCompileTaskName(variantName: String): String {
    return "compile${variantName.replaceFirstChar { char -> char.uppercaseChar() }}JavaWithJavac"
}

/**
 * 由变体名推出编译期依赖配置名，例如 `release` 对应 `releaseCompileClasspath`。
 */
internal fun toAllatoriCompileClasspathName(variantName: String): String {
    return "${variantName}CompileClasspath"
}

/**
 * 由变体名推出 Kotlin 编译任务名，例如 `release` 对应 `compileReleaseKotlin`。
 */
internal fun toAllatoriCompilerTaskName(variantName: String): String {
    return "compile${variantName.replaceFirstChar { char -> char.uppercaseChar() }}Kotlin"
}

/**
 * 从 assets 合并任务名反推 release 变体名，非 release 变体返回 `null`。
 */
internal fun String.toAllatoriMergeAssetsVariantName(): String? {
    if (!startsWith(prefix = "merge")) {
        return null
    }
    if (!endsWith(suffix = "Assets")) {
        return null
    }
    val variantName: String = removePrefix(prefix = "merge")
        .removeSuffix(suffix = "Assets")
        .replaceFirstChar { char -> char.lowercaseChar() }
    if (!variantName.endsWith(suffix = "release", ignoreCase = true)) {
        return null
    }
    return variantName
}
