plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.google.firebase.crashlytics) apply false
}

val refactorResourcesApply = tasks.register<Exec>("refactorResourcesApply") {
    group = "verification"
    description = "Kullanıcıya görünen sabit metinleri Kotlin PSI ile kaynaklara taşır."
    workingDir = rootDir
    commandLine(
        rootDir.resolve("gradlew").absolutePath,
        "-p",
        rootDir.resolve("tools/resource-refactor").absolutePath,
        "run",
        "--args=--apply --android ${rootDir.absolutePath}",
    )
}

tasks.register("refactorResources") {
    group = "verification"
    description = "Metin kaynaklarını taşır, doğrular, ilgili modülleri derler ve birim testlerini çalıştırır."
    dependsOn(refactorResourcesApply)
    dependsOn(":app:compileDebugKotlin", ":wear:compileDebugKotlin", ":app:testDebugUnitTest")
}

gradle.projectsEvaluated {
    listOf(":app:compileDebugKotlin", ":wear:compileDebugKotlin", ":app:testDebugUnitTest").forEach { path ->
        tasks.findByPath(path)?.mustRunAfter(refactorResourcesApply)
    }
}
