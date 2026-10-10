plugins {
    kotlin("jvm") version "2.3.20"
    application
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.20")
    implementation("org.json:json:20240303")
}

application {
    mainClass.set("com.yonababy.tools.RefactorResourcesKt")
}

tasks.named<JavaExec>("run") {
    jvmArgs("-Xmx2g")
}

kotlin {
    jvmToolchain(17)
}
