plugins {
    alias(libs.plugins.android.library)
    id("com.xiaopeng.build.allatori")
}

allatori {
    enabled = true
    config(path = "allatori.xml")
}

android {
    namespace = "com.xiaopeng.xposed.speed.volume.module.service"
    compileSdk {
        version = release(version = libs.versions.sdkCompile.get().toInt())
    }

    defaultConfig {
        minSdk = libs.versions.sdkMin.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        freeCompilerArgs.add("-Xstring-concat=inline")
    }
}

dependencies {
    implementation(libs.common.joor)

    compileOnly(libs.androidx.core.ktx)
    compileOnly(libs.androidx.appcompat)
    compileOnly(libs.androidx.constraint)
    compileOnly(libs.androidx.recyclerview)

    compileOnly(libs.common.xposed)
    compileOnly(libs.common.framework)
    compileOnly(libs.xpeng.car) { artifact { type = "aar" } }

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    implementation(libs.slf4j.api)
    implementation(libs.slf4j.logback)

    implementation(libs.rxjava.core)
    implementation(libs.rxjava.android)

    implementation(libs.common.guava)
}
