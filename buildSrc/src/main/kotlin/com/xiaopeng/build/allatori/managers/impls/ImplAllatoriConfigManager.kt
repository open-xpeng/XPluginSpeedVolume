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

package com.xiaopeng.build.allatori.managers.impls

import com.xiaopeng.build.allatori.AllatoriExtension
import com.xiaopeng.build.allatori.managers.IAllatoriClasspathManager
import com.xiaopeng.build.allatori.managers.IAllatoriConfigManager
import com.xiaopeng.build.commons.extensions.copyDirectoryTo
import com.xiaopeng.build.commons.extensions.getAllatoriAssetsInputRoot
import com.xiaopeng.build.commons.extensions.getAllatoriWorkDirectory
import com.xiaopeng.build.commons.extensions.toAllatoriClasspathText
import com.xiaopeng.build.commons.extensions.toAllatoriXmlText
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import java.io.File

/**
 * 基于模块脚本里的 [AllatoriExtension] 实现 [IAllatoriConfigManager]。
 */
class ImplAllatoriConfigManager(private val mProject: Project, private val mClasspathManager: IAllatoriClasspathManager) : IAllatoriConfigManager {

    override fun prepareConfigFile(variantName: String, classesRoot: File, compileTask: Task): File {
        val extension: AllatoriExtension = mProject.extensions.getByType(AllatoriExtension::class.java)
        val configTemplate: File = extension.resolveConfiguration(project = mProject)
        val workDirectory: File = mProject.getAllatoriWorkDirectory(variantName = variantName)
        workDirectory.deleteRecursively()
        workDirectory.mkdirs()

        val configFile = File(workDirectory, "allatori-expanded.xml")
        val logFile = File(workDirectory, "allatori-log.xml")
        val assetsRoot: File = prepareAssetsInput(project = mProject, variantName = variantName)
        val bootClasspathText: String = mClasspathManager.getBootClasspath(variantName = variantName, compileTask = compileTask).toAllatoriClasspathText()
        val compileClasspathText: String = mClasspathManager.getCompileClasspath(variantName = variantName).toAllatoriClasspathText()
        val configText: String = configTemplate.readText()
            .replace(oldValue = $$"${classesRoot}", newValue = classesRoot.absolutePath.toAllatoriXmlText())
            .replace(oldValue = $$"${androidJar}", newValue = bootClasspathText.toAllatoriXmlText())
            .replace(oldValue = $$"${classpathJars}", newValue = compileClasspathText.toAllatoriXmlText())
            .replace(oldValue = $$"${logFile}", newValue = logFile.absolutePath.toAllatoriXmlText())
            .replace(oldValue = $$"${assetsRoot}", newValue = assetsRoot.absolutePath.toAllatoriXmlText())
        configFile.writeText(text = replaceNaming(project = mProject, configText = configText))
        return configFile
    }

    /**
     * 把命名字典占位符换成字典的绝对路径。
     */
    private fun replaceNaming(project: Project, configText: String): String {
        if (!configText.contains($$"${naming}")) {
            return configText
        }
        val extension: AllatoriExtension = project.extensions.getByType(AllatoriExtension::class.java)
        val naming: File = extension.resolveNaming(project = project)
                           ?: throw GradleException("allatori.xml 使用了命名占位符，但模块脚本没有配置 allatori { naming(...) }")
        return configText.replace(oldValue = $$"${naming}", newValue = naming.absolutePath.toAllatoriXmlText())
    }

    /**
     * 把模块的 `src/main/assets` 拷贝到混淆中间目录，作为 Allatori 的 assets 输入。
     */
    private fun prepareAssetsInput(project: Project, variantName: String): File {
        val assetsInputRoot: File = project.getAllatoriAssetsInputRoot(variantName = variantName)
        val assetsSourceRoot: File = project.file("src/main/assets")
        if (!assetsSourceRoot.isDirectory) {
            assetsInputRoot.deleteRecursively()
            assetsInputRoot.mkdirs()
            return assetsInputRoot
        }
        assetsSourceRoot.copyDirectoryTo(target = assetsInputRoot)
        return assetsInputRoot
    }

}
