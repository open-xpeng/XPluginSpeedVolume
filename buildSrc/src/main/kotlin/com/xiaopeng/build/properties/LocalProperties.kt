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

package com.xiaopeng.build.properties

import org.gradle.api.Project
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

/**
 * 开发：本机配置文件，来自不入库的 local.properties。
 *
 * CI 环境没有该文件，此时返回空配置，由调用方使用环境变量或默认值兜底。
 */
fun Project.getLocalProperties(): Properties {
    val properties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (!localPropertiesFile.isFile) {
        return properties
    }
    localPropertiesFile.inputStream().use { stream: FileInputStream ->
        properties.load(stream)
    }
    return properties
}

/**
 * 获取配置信息，优先系统配置
 */
fun Project.getPropertyFirstSystemEnv(system: String, local: String, defaultValue: String): String {
    val envValue = providers.environmentVariable(system).orNull
    if (!envValue.isNullOrEmpty()) {
        return envValue
    }
    return getLocalProperties().getProperty(local, defaultValue)
}

/**
 * 构建：正式版版本号
 */
fun Project.getPropertiesBuildVersionCode(): Int {
    val buildVersionCode = getPropertyFirstSystemEnv("BUILD_RELEASE_CODE", "build.release.code", "")
    return when (buildVersionCode.isNotEmpty()) {
        true  -> buildVersionCode.toInt()
        false -> SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()).toInt()
    }
}

/**
 * 构建：正式版版本名
 */
fun Project.getPropertiesBuildVersionName(): String {
    return getPropertyFirstSystemEnv("BUILD_RELEASE_NAME", "build.release.name", "1.0.0")
}

/**
 * 构建：正式版密码，未配置且当前是发布构建时直接失败，避免执行到签名步骤才报 keystore 异常
 */
fun Project.getPropertiesBuildReleasePassword(): String {
    val buildReleasePassword = getPropertyFirstSystemEnv("BUILD_RELEASE_PASSWORD", "build.release.password", "")
    val buildingRelease = gradle.startParameter.taskNames.any { taskName: String ->
        taskName.endsWith(suffix = "Release") ||
        taskName.endsWith(suffix = "ReleaseBundle")
    }
    if (!buildingRelease) {
        return buildReleasePassword
    }
    if (buildReleasePassword.isEmpty()) {
        error("缺少 release 签名密码：请在 local.properties 配置 build.release.password，或设置环境变量 BUILD_RELEASE_PASSWORD")
    }
    return buildReleasePassword
}
