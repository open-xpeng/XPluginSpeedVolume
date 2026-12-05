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

import com.xiaopeng.build.commons.extensions.getAllatoriAssetsInputRoot
import com.xiaopeng.build.commons.extensions.getAllatoriAssetsOutputRoot
import com.xiaopeng.build.commons.extensions.toAllatoriMergeAssetsVariantName
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import java.io.File

/**
 * 把 Allatori 输出的 assets 覆盖到变体合并后的 assets 目录。
 */
class AllatoriAssetsModule(private val mProject: Project, private val mMergeAssetsTask: Task) {

    /**
     * 变体名，例如 `mergeReleaseAssets` 对应 `release`。
     */
    private val mVariantName: String = requireNotNull(mMergeAssetsTask.name.toAllatoriMergeAssetsVariantName()) {
        "AllatoriAssetsModule 只支持 release 变体的 assets 合并任务：${mMergeAssetsTask.name}"
    }

    /**
     * 用 Allatori 的 assets 输出覆盖 assets 合并任务的产物。
     */
    fun writeBack() {
        val outputRoot: File = mProject.getAllatoriAssetsOutputRoot(variantName = mVariantName)
        if (!outputRoot.isDirectory) {
            throw GradleException("Allatori[$mVariantName] 未产出 assets 输出目录：${outputRoot.path}")
        }
        val mergedRoot: File = resolveMergedRoot()
        val inputRoot: File = mProject.getAllatoriAssetsInputRoot(variantName = mVariantName)
        copyChangedFiles(inputRoot = inputRoot, outputRoot = outputRoot, mergedRoot = mergedRoot)
    }

    /**
     * 确定地解析 assets 合并任务的输出目录。
     */
    private fun resolveMergedRoot(): File {
        val mergedRoots: List<File> = mMergeAssetsTask.outputs.files.files.filter { directory: File -> directory.isDirectory }
        return mergedRoots.singleOrNull()
               ?: throw GradleException("Allatori[$mVariantName] 期望 ${mMergeAssetsTask.name} 只有一个输出目录，实际 ${mergedRoots.size} 个")
    }

    /**
     * 只把 Allatori 改动过的文件覆盖到合并产物，未改动的文件保持合并结果不变。
     */
    private fun copyChangedFiles(inputRoot: File, outputRoot: File, mergedRoot: File) {
        outputRoot.walkTopDown()
            .filter { file: File -> file.isFile }
            .forEach { outputFile: File ->
                if (isUnchanged(inputRoot = inputRoot, outputRoot = outputRoot, outputFile = outputFile)) {
                    return@forEach
                }
                val relativePath: String = outputFile.relativeTo(outputRoot).invariantSeparatorsPath
                val targetFile = File(mergedRoot, relativePath)
                targetFile.parentFile?.mkdirs()
                outputFile.copyTo(target = targetFile, overwrite = true)
            }
    }

    /**
     * 判断输出文件与对应的输入文件内容是否一致。
     */
    private fun isUnchanged(inputRoot: File, outputRoot: File, outputFile: File): Boolean {
        val inputFile = File(inputRoot, outputFile.relativeTo(outputRoot).invariantSeparatorsPath)
        if (!inputFile.isFile) {
            return false
        }
        if (inputFile.length() != outputFile.length()) {
            return false
        }
        return inputFile.readBytes().contentEquals(outputFile.readBytes())
    }

}
