import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo de lógica pura (sin Android): cálculos, formatos y generación del Excel.
// Se prueba con tests unitarios normales de JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
