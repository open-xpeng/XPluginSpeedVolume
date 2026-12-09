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

package com.xiaopeng.build.allatori

import com.xiaopeng.build.allatori.modules.AllatoriAssetsModule
import com.xiaopeng.build.allatori.modules.AllatoriObfuscateModule
import com.xiaopeng.build.allatori.modules.AllatoriSnapshotModule
import com.xiaopeng.build.commons.extensions.getAllatoriAssetsOutputRoot
import com.xiaopeng.build.commons.extensions.toAllatoriCompilerTaskName
import com.xiaopeng.build.commons.extensions.toAllatoriMergeAssetsVariantName
import com.xiaopeng.build.commons.extensions.toAllatoriReleaseVariantName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task

/**
 * 为 Android 应用工程接入 Allatori 混淆。
 */
class AllatoriPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val extension: AllatoriExtension = project.extensions.create("allatori", AllatoriExtension::class.java)
        project.tasks.configureEach {
            val task: Task = this
            val variantName: String? = name.toAllatoriReleaseVariantName()
            if (variantName != null) {
                configureObfuscateTask(project = project, extension = extension, variantName = variantName, compileTask = task)
                return@configureEach
            }
            val assetsVariantName: String? = name.toAllatoriMergeAssetsVariantName()
            if (assetsVariantName != null) {
                configureAssetsTask(project = project, extension = extension, variantName = assetsVariantName, mergeAssetsTask = task)
            }
        }
    }

    /**
     * 编译开始前还原未混淆快照，编译结束后执行混淆。
     */
    private fun configureObfuscateTask(project: Project, extension: AllatoriExtension, variantName: String, compileTask: Task) {
        val snapshotModule = AllatoriSnapshotModule(mProject = project, mCompileTask = compileTask)
        compileTask.doFirst {
            snapshotModule.restore()
        }
        if (!extension.enabled) {
            return
        }
        compileTask.inputs.file(project.provider {
            extension.resolveConfiguration(project = project)
        })
        compileTask.inputs
            .files(project.provider {
                listOfNotNull(extension.resolveNaming(project = project))
            })
            .withPropertyName("allatoriNaming")
        compileTask.inputs.dir(project.provider {
            project.file("src/main/assets").takeIf { directory -> directory.isDirectory }
        })
            .withPropertyName("allatoriAssets")
            .optional()
        compileTask.outputs.dir(project.provider { project.getAllatoriAssetsOutputRoot(variantName = variantName) })
            .withPropertyName("allatoriObfuscatedAssets")
        compileTask.doLast {
            val obfuscateModule = AllatoriObfuscateModule(mProject = project, mCompileTask = compileTask)
            obfuscateModule.obfuscate()
        }
    }

    /**
     * assets 合并结束后，用 Allatori 的输出覆盖合并产物。
     */
    private fun configureAssetsTask(project: Project, extension: AllatoriExtension, variantName: String, mergeAssetsTask: Task) {
        mergeAssetsTask.inputs.property("allatoriEnabled", project.provider { extension.enabled })
        if (!extension.enabled) {
            return
        }
        mergeAssetsTask.dependsOn(toAllatoriCompilerTaskName(variantName = variantName))
        mergeAssetsTask.inputs
            .dir(project.provider {
                project.getAllatoriAssetsOutputRoot(variantName = variantName)
            })
            .withPropertyName("allatoriObfuscatedAssets")
        mergeAssetsTask.doLast {
            val assetsModule = AllatoriAssetsModule(mProject = project, mMergeAssetsTask = mergeAssetsTask)
            assetsModule.writeBack()
        }
    }

}
