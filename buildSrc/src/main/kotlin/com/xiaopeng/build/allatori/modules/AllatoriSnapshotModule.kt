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

package com.xiaopeng.build.allatori.modules

import com.xiaopeng.build.commons.extensions.copyDirectoryTo
import com.xiaopeng.build.commons.extensions.getAllatoriClassesRoot
import com.xiaopeng.build.commons.extensions.getAllatoriSnapshotRoot
import com.xiaopeng.build.commons.extensions.toAllatoriReleaseVariantName
import org.gradle.api.Project
import org.gradle.api.Task
import java.io.File

/**
 * 维护变体 Kotlin 编译输出的未混淆快照。
 *
 * Allatori 会原地改写编译输出，而 Kotlin 增量编译的缓存基于未混淆的 class。
 * 若下一次编译沿用混淆后的输出，新编译出来的 class 会引用未混淆的类名，
 * 运行期就会出现 `NoClassDefFoundError`，因此每次混淆前保存、编译前还原。
 */
class AllatoriSnapshotModule(private val mProject: Project, private val mCompileTask: Task) {

    /**
     * 变体名，由 Kotlin 编译任务名推导，例如 `compileReleaseKotlin` 对应 `release`。
     */
    private val mVariantName: String = requireNotNull(mCompileTask.name.toAllatoriReleaseVariantName()) {
        "AllatoriSnapshotModule 只支持 release 变体的 Kotlin 编译任务：${mCompileTask.name}"
    }

    /**
     * 把当前编译输出保存为未混淆快照，必须在 Allatori 运行前调用。
     */
    fun save() {
        val classesRoot: File = getClassesRoot()
        val snapshotRoot: File = mProject.getAllatoriSnapshotRoot(variantName = mVariantName)
        classesRoot.copyDirectoryTo(target = snapshotRoot)
    }

    /**
     * 用未混淆快照还原编译输出目录，必须在编译任务开始前调用。
     */
    fun restore() {
        val snapshotRoot: File = mProject.getAllatoriSnapshotRoot(variantName = mVariantName)
        if (!snapshotRoot.isDirectory) {
            return
        }
        snapshotRoot.copyDirectoryTo(target = getClassesRoot())
    }

    /**
     * 该变体的 Kotlin 编译输出目录。
     */
    private fun getClassesRoot(): File {
        return mProject.getAllatoriClassesRoot(variantName = mVariantName, compileTaskName = mCompileTask.name)
    }

}
