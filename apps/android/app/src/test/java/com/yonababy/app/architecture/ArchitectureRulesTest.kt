package com.yonababy.app.architecture

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArchitectureRulesTest {
    private val root = forumRoot()

    @Test
    fun viewModelsDoNotTakeAndroidOrSdkTypes() {
        val offenders = kotlinFiles(root).filter { file ->
            file.path.contains("/viewmodel/") && file.readText().let { text ->
                text.contains("android.content.Context") ||
                    text.contains("NavController") ||
                    text.contains("Firebase") ||
                    text.contains("AdsRuntime") ||
                    text.contains("LocalCache") ||
                    text.contains("retrofit2")
            }
        }.map { it.path }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun domainDoesNotDependOnAndroidRetrofitOrCompose() {
        val offenders = kotlinFiles(root).filter { file ->
            file.path.contains("/domain/") && file.readText().let { text ->
                text.contains("android.") ||
                    text.contains("androidx.compose") ||
                    text.contains("retrofit2") ||
                    text.contains("Firebase")
            }
        }.map { it.path }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun sessionRepositoryIsGone() {
        val hits = kotlinFiles(root).filter { it.readText().contains("SessionRepository") }.map { it.name }
        assertTrue(hits.joinToString(), hits.isEmpty())
    }

    private fun kotlinFiles(dir: File): List<File> = dir.walkTopDown().filter { it.extension == "kt" }.toList()

    private fun forumRoot(): File {
        val candidates = listOf(
            File("src/main/java/com/yonababy/app"),
            File("app/src/main/java/com/yonababy/app"),
        )
        return candidates.first { it.exists() }
    }
}
