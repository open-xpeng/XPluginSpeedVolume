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

import com.xiaopeng.build.allatori.managers.IAllatoriClasspathManager
import com.xiaopeng.build.allatori.managers.IAllatoriConfigManager
import com.xiaopeng.build.allatori.managers.IAllatoriObfuscateManager
import com.xiaopeng.build.allatori.managers.impls.ImplAllatoriClasspathManager
import com.xiaopeng.build.allatori.managers.impls.ImplAllatoriConfigManager
import com.xiaopeng.build.allatori.managers.impls.ImplAllatoriObfuscateManager
import com.xiaopeng.build.commons.extensions.getAllatoriAssetsOutputRoot
import com.xiaopeng.build.commons.extensions.getAllatoriClassesRoot
import com.xiaopeng.build.commons.extensions.toAllatoriReleaseVariantName
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import java.io.File

/**
 * 完成一次变体的 Allatori 混淆。
 *
 * 流程为：移除特殊文件、保存未混淆快照、展开配置、执行 Allatori、用混淆产物替换编译输出。
 * 替换是原地完成的，后续 dex 流程无需感知混淆步骤。
 */
class AllatoriObfuscateModule(private val mProject: Project, private val mCompileTask: Task) {

    /**
     * 变体名，由 Kotlin 编译任务名推导，例如 `compileReleaseKotlin` 对应 `release`。
     */
    private val mVariantName: String = requireNotNull(mCompileTask.name.toAllatoriReleaseVariantName()) {
        "AllatoriObfuscateModule 只支持 release 变体的 Kotlin 编译任务：${mCompileTask.name}"
    }

    /**
     * 需要提前移除的特殊文件，相对 Kotlin 编译输出目录。
     *
     * `META-INF/app.kotlin_module` 是 Kotlin 编译器为当前模块生成的模块元数据，
     * 只服务于模块之间的编译期依赖解析；`app` 是叶子模块，运行期用不到，也不会打进 APK。
     */
    private val mSpecialFilePaths: List<String> = listOf("META-INF/${mProject.name}.kotlin_module")

    private val mClasspathManager: IAllatoriClasspathManager = ImplAllatoriClasspathManager(mProject = mProject)

    private val mConfigManager: IAllatoriConfigManager = ImplAllatoriConfigManager(mProject = mProject, mClasspathManager = mClasspathManager)

    private val mObfuscateManager: IAllatoriObfuscateManager = ImplAllatoriObfuscateManager()

    private val mSnapshotModule = AllatoriSnapshotModule(mProject = mProject, mCompileTask = mCompileTask)

    /**
     * 执行一次混淆，必须在 Kotlin 编译任务结束后调用。
     */
    fun obfuscate() {
        val classesRoot: File = mProject.getAllatoriClassesRoot(variantName = mVariantName, compileTaskName = mCompileTask.name)
        require(classesRoot.isDirectory) {
            "Allatori 混淆输入目录不存在：${classesRoot.path}"
        }

        removeSpecialFiles(directory = classesRoot)
        mSnapshotModule.save()

        val configFile: File = mConfigManager.prepareConfigFile(variantName = mVariantName, classesRoot = classesRoot, compileTask = mCompileTask)
        val obfuscatedRoot: File = getObfuscatedRoot(classesRoot = classesRoot)
        obfuscatedRoot.deleteRecursively()
        mObfuscateManager.obfuscate(variantName = mVariantName, configFile = configFile)
        ensureAssetsOutputRoot()

        replaceClassesRoot(classesRoot = classesRoot, obfuscatedRoot = obfuscatedRoot)
    }

    /**
     * 保证 Allatori 的 assets 输出目录存在。
     *
     * 模块没有 `src/main/assets` 时输入目录是空的，Allatori 不会创建对应的输出目录；
     * 而该目录既是编译任务声明的输出，又是 assets 合并任务声明的输入，
     * 缺失会让 `mergeReleaseAssets` 这类任务的输入校验直接失败。
     */
    private fun ensureAssetsOutputRoot() {
        val assetsOutputRoot: File = mProject.getAllatoriAssetsOutputRoot(variantName = mVariantName)
        if (!assetsOutputRoot.isDirectory) {
            assetsOutputRoot.mkdirs()
        }
    }

    /**
     * 移除会导致替换失败的特殊文件，原因见 [mSpecialFilePaths]。
     *
     * 这些文件会被 Allatori 当作资源复制，而 Allatori 在构建 JVM 内运行结束后仍持有它们的
     * 文件句柄，Windows 上无法删除，导致随后替换 class 目录失败，所以在混淆前先删掉。
     */
    private fun removeSpecialFiles(directory: File) {
        mSpecialFilePaths.forEach { relativePath: String ->
            val specialFile = File(directory, relativePath)
            specialFile.delete()
        }
    }

    /**
     * Allatori 的产物目录，与编译输出目录平级。
     */
    private fun getObfuscatedRoot(classesRoot: File): File {
        return File(classesRoot.parentFile, "${classesRoot.name}-obfuscated")
    }

    /**
     * 用 Allatori 的输出目录替换原始编译输出目录。
     */
    private fun replaceClassesRoot(classesRoot: File, obfuscatedRoot: File) {
        if (!obfuscatedRoot.isDirectory) {
            throw GradleException("Allatori[$mVariantName] 未生成混淆产物：${obfuscatedRoot.path}")
        }

        classesRoot.deleteRecursively()
        if (!obfuscatedRoot.renameTo(classesRoot)) {
            obfuscatedRoot.copyRecursively(target = classesRoot, overwrite = true)
            obfuscatedRoot.deleteRecursively()
        }
    }

}
