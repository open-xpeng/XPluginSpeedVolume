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

import com.xiaopeng.build.properties.getPropertiesBuildReleasePassword
import com.xiaopeng.build.properties.getPropertiesBuildVersionCode
import com.xiaopeng.build.properties.getPropertiesBuildVersionName

plugins {
    alias(libs.plugins.android.application)
    id("com.xiaopeng.build.allatori")
}

android {
    namespace = "com.xiaopeng.xposed.speed.volume"
    compileSdk {
        version = release(version = libs.versions.sdkCompile.get().toInt())
    }
    defaultConfig {
        applicationId = "com.xiaopeng.xposed.speed.volume"
        minSdk = libs.versions.sdkMin.get().toInt()
        targetSdk = libs.versions.sdkTarget.get().toInt()
        versionCode = getPropertiesBuildVersionCode()
        versionName = getPropertiesBuildVersionName()
        base.archivesName = "XPluginSpeedVolume-$versionName-$versionCode"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = false
        buildConfig = true
    }
    packaging {
        resources.excludes.add("kotlin/**")
        resources.excludes.add("kotlin-tooling-metadata.json")
        resources.excludes.add("DebugProbesKt.bin")
        resources.excludes.add("META-INF/README.txt")
        resources.excludes.add("META-INF/COPYRIGHT")
        resources.excludes.add("META-INF/**.version")
        resources.excludes.add("META-INF/**.textproto")
        resources.excludes.add("META-INF/androidx/**")
        resources.excludes.add("META-INF/com/android/**")
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("app.jks")
            storePassword = "123456"
            keyAlias = "debug"
            keyPassword = "123456"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = true
        }
        create("release") {
            storeFile = file("app.jks")
            storePassword = "123456"
            keyAlias = "release"
            keyPassword = getPropertiesBuildReleasePassword()
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = true
        }
    }
    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
        }
    }
}

allatori {
    enabled = true
    config(path = "allatori.xml")
    naming(path = "src/main/keepRules/proguard-dic-6.txt")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        freeCompilerArgs.add("-Xstring-concat=inline")
    }
}

dependencies {
    implementation(project(":modules:instrument"))
    implementation(project(":modules:service"))
    implementation(project(":modules:settings"))

    implementation(libs.common.joor)

    compileOnly(libs.androidx.core.ktx)
    compileOnly(libs.androidx.appcompat)
    compileOnly(libs.androidx.constraint)
    compileOnly(libs.androidx.recyclerview)

    compileOnly(libs.common.xposed)
    compileOnly(libs.common.framework)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    implementation(libs.slf4j.api)
    implementation(libs.slf4j.logback)

    implementation(libs.rxjava.core)
    implementation(libs.rxjava.android)

    implementation(libs.okhttp.api)
    implementation(libs.okhttp.log)

    implementation(libs.common.io)
    implementation(libs.common.gson)
    implementation(libs.common.guava)

    testImplementation(libs.common.junit)

}
