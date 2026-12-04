import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.ktlint) apply false
}

// Estilo de Kotlin comprobado en core, shared y androidApp (legacy-app no está en el build).
// Reglas en .editorconfig: `./gradlew ktlintCheck` para revisar y `ktlintFormat` para corregir.
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    configure<KtlintExtension> {
        version.set(rootProject.libs.versions.ktlint)
        filter {
            exclude { it.file.path.contains("${File.separator}build${File.separator}") }
        }
    }
}
