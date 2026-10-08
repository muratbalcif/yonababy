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
                    text.contains("android.app.Activity") ||
                    text.contains("androidx.fragment") ||
                    text.contains("NavController") ||
                    text.contains("Firebase") ||
                    text.contains("AdsRuntime") ||
                    text.contains("LocalCache") ||
                    text.contains("retrofit2") ||
                    text.contains(".data.api.") ||
                    text.contains("android.util.Log")
            }
        }.map { it.path }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun screensDoNotTakeViewModelsRepositoriesOrApis() {
        val offenders = kotlinFiles(root).filter { file ->
            file.path.contains("/page/") && file.readText().let { text ->
                text.contains(".viewmodel.") ||
                    text.contains("hiltViewModel") ||
                    text.contains(".domain.repository.") ||
                    text.contains(".data.api.") ||
                    text.contains("AdsRuntime") ||
                    text.contains("NavController") ||
                    text.contains("Firebase")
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

    @Test
    fun navigationHostDoesNotOwnFeatureApisOrLogs() {
        val host = File(root, "navigation/AppNavHost.kt").readText()
        val offenders = listOf(
            ".domain.repository",
            ".data.api",
            "NotificationViewModel",
            "AppLogs",
            "AdsRuntime.current",
            "collectAsState()",
        ).filter { host.contains(it) }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun globalLogAndAdSingletonsAreGone() {
        val hits = kotlinFiles(root).filter { file ->
            val text = file.readText()
            text.contains("AppLogs") || text.contains("AdsRuntime.current") || text.contains("Call<") || text.contains(".execute()")
        }.map { it.path }
        assertTrue(hits.joinToString(), hits.isEmpty())
    }

    @Test
    fun dataLayerDoesNotKnowUiOrNavigation() {
        val offenders = kotlinFiles(root).filter { file ->
            file.path.contains("/data/") && file.readText().let { text ->
                text.contains("androidx.compose") ||
                    text.contains("NavController") ||
                    text.contains("/viewmodel/")
            }
        }.map { it.path }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun presentationDoesNotCallTransport() {
        val offenders = kotlinFiles(root).filter { file ->
            val presentation = file.path.contains("/presentation/") || file.path.contains("/viewmodel/")
            presentation && file.readText().let { text ->
                text.contains("retrofit2") ||
                    text.contains(".data.api.") ||
                    text.contains("Firebase")
            }
        }.map { it.path }
        assertTrue(offenders.joinToString(), offenders.isEmpty())
    }

    @Test
    fun viewModelStateUsesLifecycleCollection() {
        val hits = kotlinFiles(root).filter { it.readText().contains("collectAsState()") }.map { it.path }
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
