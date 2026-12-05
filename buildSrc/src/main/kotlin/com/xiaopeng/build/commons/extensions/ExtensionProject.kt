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

import org.gradle.api.Project
import java.io.File

/**
 * 该变体的 Kotlin 编译输出目录。AGP 9 的内建 Kotlin 统一输出到 `built_in_kotlinc` 下。
 */
internal fun Project.getAllatoriClassesRoot(variantName: String, compileTaskName: String): File {
    return layout.buildDirectory.get().asFile.resolve("intermediates/built_in_kotlinc/$variantName/$compileTaskName/classes")
}

/**
 * 该变体的未混淆 class 快照目录。
 */
internal fun Project.getAllatoriSnapshotRoot(variantName: String): File {
    return layout.buildDirectory.get().asFile.resolve("intermediates/allatori-snapshot/$variantName")
}

/**
 * 该变体的混淆中间产物目录，用于存放展开后的配置与 Allatori 日志。
 */
internal fun Project.getAllatoriWorkDirectory(variantName: String): File {
    return layout.buildDirectory.get().asFile.resolve("intermediates/allatori/$variantName")
}

/**
 * 该变体参与 Allatori 内容改写的 assets 输入目录，由模块的 `src/main/assets` 拷贝而来。
 *
 * Allatori 只会改写自己输入目录树里的文件，Android 的 assets 默认不经过它，
 * 因此先把需要改写的内容搬到中间目录再喂给 Allatori。
 */
internal fun Project.getAllatoriAssetsInputRoot(variantName: String): File {
    return getAllatoriWorkDirectory(variantName = variantName).resolve("assets")
}

/**
 * Allatori 改写后的 assets 输出目录，与 [getAllatoriAssetsInputRoot] 平级。
 */
internal fun Project.getAllatoriAssetsOutputRoot(variantName: String): File {
    return getAllatoriWorkDirectory(variantName = variantName).resolve("assets-obfuscated")
}
