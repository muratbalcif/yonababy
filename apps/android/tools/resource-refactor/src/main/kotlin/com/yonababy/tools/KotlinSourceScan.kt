@file:OptIn(org.jetbrains.kotlin.K1Deprecation::class)

package com.yonababy.tools

import org.jetbrains.kotlin.cli.common.messages.MessageRenderer
import org.jetbrains.kotlin.cli.common.messages.PrintingMessageCollector
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtEscapeStringTemplateEntry
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.KtStringTemplateEntryWithExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtTreeVisitorVoid
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtValueArgumentList
import java.nio.file.Path
import kotlin.io.path.readText

internal enum class PlacementKind {
    INLINE,
    HOIST,
    GET_STRING,
    MANUAL,
}

internal data class StringHit(
    val file: Path,
    val module: String,
    val rClass: String,
    val line: Int,
    val start: Int,
    val end: Int,
    val text: String,
    val feature: String,
    val placement: PlacementKind,
    val detail: String,
    val getter: String? = null,
    val braceOffset: Int? = null,
)

internal class KotlinSourceScan(private val modules: List<SourceModule>) {
    @Suppress("DEPRECATION")
    fun collect(): List<StringHit> {
        val disposable = Disposer.newDisposable()
        try {
            val configuration = CompilerConfiguration()
            configuration.put(CommonConfigurationKeys.MODULE_NAME, "resource-refactor")
            configuration.put(
                CommonConfigurationKeys.MESSAGE_COLLECTOR_KEY,
                PrintingMessageCollector(System.err, MessageRenderer.PLAIN_RELATIVE_PATHS, false),
            )
            val environment = KotlinCoreEnvironment.createForProduction(
                disposable,
                configuration,
                EnvironmentConfigFiles.JVM_CONFIG_FILES,
            )
            val factory = KtPsiFactory(environment.project, markGenerated = false)
            return modules.flatMap { module ->
                module.sources.flatMap { file ->
                    val text = file.readText()
                    val parsed = factory.createFile(file.fileName.toString(), text)
                    val found = mutableListOf<StringHit>()
                    parsed.accept(object : KtTreeVisitorVoid() {
                        override fun visitStringTemplateExpression(expression: KtStringTemplateExpression) {
                            super.visitStringTemplateExpression(expression)
                            classify(module, file, text, expression)?.let(found::add)
                        }
                    })
                    found
                }
            }
        } finally {
            Disposer.dispose(disposable)
        }
    }
}

private fun classify(module: SourceModule, file: Path, source: String, expression: KtStringTemplateExpression): StringHit? {
    if (expression.parents().any { it is KtAnnotationEntry }) return null
    if (insideParameterDefault(expression)) {
        val decoded = decodePlain(expression) ?: return null
        if (!looksLikeCopy(decoded)) return null
        return hit(module, file, source, expression, decoded, PlacementKind.MANUAL, "parametre varsayılanı")
    }
    val role = displayRole(expression)
    if (role == null) {
        val listed = decodePlain(expression) ?: return null
        if (!looksLikeCopy(listed)) return null
        val callee = nearestCall(expression)?.let(::calleeName)
        if (callee in setOf("listOf", "setOf", "mutableListOf", "mapOf", "mutableStateOf", "mutableStateListOf", "mutableStateMapOf")) {
            return hit(module, file, source, expression, listed, PlacementKind.MANUAL, "liste veya durum sabiti")
        }
        if (callee in textCalls || callee in labelCalls || callee in titleCalls || callee == "showSnackbar") {
            return hit(module, file, source, expression, listed, PlacementKind.MANUAL, "koşullu veya dolaylı metin")
        }
        return null
    }
    val plain = decodePlain(expression)
    if (plain == null) {
        return hit(module, file, source, expression, preview(expression), PlacementKind.MANUAL, "formatlı metin")
    }
    if (!looksLikeCopy(plain)) return null
    if (isComparison(expression)) {
        return hit(module, file, source, expression, plain, PlacementKind.MANUAL, "karşılaştırma veya anahtar")
    }
    if (role == DisplayRole.CHANNEL || role == DisplayRole.NOTIFICATION) {
        val getter = contextGetter(expression)
            ?: return hit(module, file, source, expression, plain, PlacementKind.MANUAL, "bildirim metni, Context yok")
        return hit(module, file, source, expression, plain, PlacementKind.GET_STRING, role.name, getter)
    }
    val place = composablePlace(expression)
    val conditional = expression.parents().any { it is KtBinaryExpression && it.operationReference.text == "?:" }
    if (conditional && place.kind == PlacementKind.INLINE) {
        val brace = composableBrace(expression)
            ?: return hit(module, file, source, expression, plain, PlacementKind.MANUAL, "elvis, gövde bloğu yok")
        return hit(module, file, source, expression, plain, PlacementKind.HOIST, "elvis", braceOffset = brace)
    }
    return when (place.kind) {
        PlacementKind.INLINE -> hit(module, file, source, expression, plain, PlacementKind.INLINE, role.name)
        PlacementKind.HOIST -> hit(
            module, file, source, expression, plain, PlacementKind.HOIST, role.name, braceOffset = place.brace,
        )
        else -> hit(module, file, source, expression, plain, PlacementKind.MANUAL, place.detail)
    }
}

private enum class DisplayRole { TEXT, LABEL, TITLE, DESCRIPTION, SNACKBAR, CHANNEL, NOTIFICATION }

private fun displayRole(expression: KtStringTemplateExpression): DisplayRole? {
    val assignment = assignmentOf(expression)
    if (assignment != null && assignment.left?.text == "contentDescription" && assignment.right == expression) {
        return DisplayRole.DESCRIPTION
    }
    val argument = argumentOf(expression) ?: return null
    val call = callOf(argument) ?: return null
    val callee = calleeName(call) ?: return null
    val name = argument.getArgumentName()?.asName?.asString()
    val index = call.valueArguments.indexOf(argument)
    if (name == "contentDescription") return DisplayRole.DESCRIPTION
    if (callee in textCalls && (name == "text" || (name == null && index == 0))) return DisplayRole.TEXT
    if (callee in labelCalls && (name == "label" || (name == null && index == 0))) return DisplayRole.LABEL
    if (callee in titleCalls && (name == "title" || (name == null && index == 0))) return DisplayRole.TITLE
    if (callee == "SpiritRow" && (name == "body" || (name == null && index == 1))) return DisplayRole.TEXT
    if (callee == "SectionTitle" && (name == "action" || (name == null && index == 1))) return DisplayRole.TEXT
    if (callee == "showSnackbar" && (name == null && index == 0 || name == "message" || name == "actionLabel")) {
        return DisplayRole.SNACKBAR
    }
    if (callee == "NotificationChannel" && index == 1) return DisplayRole.CHANNEL
    if (callee in setOf("setContentTitle", "setContentText") && (name == null && index == 0 || name == "title" || name == "text")) {
        return DisplayRole.NOTIFICATION
    }
    return null
}

private fun assignmentOf(expression: PsiElement): KtBinaryExpression? {
    val parent = skipParens(expression)
    val binary = parent as? KtBinaryExpression ?: return null
    if (binary.operationReference.text != "=") return null
    return binary
}

private fun argumentOf(expression: PsiElement): KtValueArgument? {
    var current = skipParens(expression)
    if (current is KtBinaryExpression && current.operationReference.text == "?:") {
        current = current.parent
    }
    return current as? KtValueArgument
}

private fun callOf(argument: KtValueArgument): KtCallExpression? {
    val list = argument.parent as? KtValueArgumentList ?: return null
    return list.parent as? KtCallExpression
}

private fun skipParens(expression: PsiElement): PsiElement {
    var current = expression.parent
    while (current is KtParenthesizedExpression) current = current.parent
    return current
}

private data class Place(val kind: PlacementKind, val detail: String, val brace: Int? = null)

private fun composablePlace(expression: PsiElement): Place {
    var node: PsiElement? = expression.parent
    var hoist = false
    while (node != null) {
        if (node is KtLambdaExpression) {
            val call = enclosingCall(node)
            val callee = call?.let(::calleeName)
            val argName = lambdaArgumentName(node)
            if (!isComposableLambda(callee, argName)) hoist = true
        }
        if (node is KtNamedFunction && isComposable(node)) {
            val block = node.bodyBlockExpression
                ?: return Place(PlacementKind.MANUAL, "composable gövdesi blok değil")
            val brace = block.textRange.startOffset
            return if (hoist) Place(PlacementKind.HOIST, "hoist", brace) else Place(PlacementKind.INLINE, "inline")
        }
        node = node.parent
    }
    return Place(PlacementKind.MANUAL, "composable bağlamı yok")
}

private fun enclosingCall(lambda: KtLambdaExpression): KtCallExpression? {
    var parent = lambda.parent
    if (parent is KtLambdaArgument) parent = parent.parent
    if (parent is KtValueArgument) parent = parent.parent?.parent
    return parent as? KtCallExpression
}

private fun lambdaArgumentName(lambda: KtLambdaExpression): String? {
    val parent = lambda.parent
    if (parent is KtLambdaArgument) return null
    val argument = parent as? KtValueArgument ?: return null
    return argument.getArgumentName()?.asName?.asString()
}

private fun isComposableLambda(callee: String?, argumentName: String?): Boolean {
    if (argumentName != null) return argumentName in composableArguments
    return callee in trailingComposable
}

private fun isComposable(function: KtNamedFunction): Boolean =
    function.annotationEntries.any { it.shortName?.asString() == "Composable" }

private fun composableBrace(expression: PsiElement): Int? {
    var node: PsiElement? = expression.parent
    while (node != null) {
        if (node is KtNamedFunction && isComposable(node)) {
            return node.bodyBlockExpression?.textRange?.startOffset
        }
        node = node.parent
    }
    return null
}

private fun contextGetter(expression: PsiElement): String? {
    var node: PsiElement? = expression
    while (node != null) {
        if (node is KtNamedFunction) {
            val context = node.valueParameters.firstOrNull { it.name == "context" }
            if (context != null) return "context.getString"
        }
        if (node is KtClass) {
            val supers = node.superTypeListEntries.joinToString(" ") { it.text }
            if (supers.contains("Application")) return "getString"
        }
        node = node.parent
    }
    return null
}

private fun insideParameterDefault(expression: PsiElement): Boolean {
    var node: PsiElement? = expression
    while (node != null) {
        if (node is KtParameter) return true
        if (node is KtNamedFunction || node is KtClass) return false
        node = node.parent
    }
    return false
}

private fun isComparison(expression: PsiElement): Boolean {
    val parent = skipParens(expression)
    if (parent is KtBinaryExpression) {
        val op = parent.operationReference.text
        if (op in setOf("==", "!=", "===", "!==")) return true
    }
    return parent.javaClass.simpleName.contains("WhenCondition")
}

private fun calleeName(call: KtCallExpression): String? =
    call.calleeExpression?.text?.substringAfterLast('.')

private fun nearestCall(expression: PsiElement): KtCallExpression? {
    var node = expression.parent
    while (node != null) {
        if (node is KtCallExpression) return node
        if (node is KtNamedFunction || node is KtClass) return null
        node = node.parent
    }
    return null
}

private fun decodePlain(expression: KtStringTemplateExpression): String? {
    if (expression.entries.any { it is KtStringTemplateEntryWithExpression }) return null
    return buildString {
        for (entry in expression.entries) {
            when (entry) {
                is KtLiteralStringTemplateEntry -> append(entry.text)
                is KtEscapeStringTemplateEntry -> append(entry.unescapedValue)
                else -> return null
            }
        }
    }
}

private fun preview(expression: KtStringTemplateExpression): String =
    expression.text.trim().removeSurrounding("\"").take(160)

private fun hit(
    module: SourceModule,
    file: Path,
    source: String,
    expression: PsiElement,
    text: String,
    placement: PlacementKind,
    detail: String,
    getter: String? = null,
    braceOffset: Int? = null,
): StringHit = StringHit(
    file = file,
    module = module.name,
    rClass = module.rClass,
    line = source.substring(0, expression.textRange.startOffset).count { it == '\n' } + 1,
    start = expression.textRange.startOffset,
    end = expression.textRange.endOffset,
    text = text,
    feature = featureOf(file.toString()),
    placement = placement,
    detail = detail,
    getter = getter,
    braceOffset = braceOffset,
)

private fun PsiElement.parents(): Sequence<PsiElement> = generateSequence(parent) { it.parent }

internal fun looksLikeCopy(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.length < 2 || trimmed.length > 500) return false
    if (trimmed.startsWith("http") || trimmed.startsWith("/") || trimmed.startsWith("@")) return false
    if (trimmed.contains("://")) return false
    if (trimmed.matches(Regex("^[a-z0-9_.:/@+\\-]+$"))) return false
    if (trimmed.matches(Regex("^[A-Z0-9_]+$"))) return false
    if (trimmed.any { it in "çğıöşüÇĞİÖŞÜ" }) return true
    if (trimmed in shortUiWords) return true
    if (trimmed.any { it.isWhitespace() }) return true
    return trimmed.length >= 8 && trimmed.first().isUpperCase() && trimmed.none { it == '_' || it == '.' }
}

internal fun featureOf(path: String): String {
    val normalized = path.replace('\\', '/')
    Regex("/feature/([^/]+)/").find(normalized)?.let { return it.groupValues[1] }
    return when {
        normalized.contains("/wear/") -> "wear"
        normalized.contains("/watchface/") -> "watch"
        normalized.contains("/navigation/") -> "nav"
        else -> "common"
    }
}

private val textCalls = setOf("Text", "BasicText")
private val labelCalls = setOf(
    "PrimaryButton", "SecondaryButton", "QuietLink", "MenuRow", "SpiritLink", "SettingRow", "SegmentLabel",
)
private val titleCalls = setOf(
    "ScreenToolbar",
    "TopAppBar",
    "CenterAlignedTopAppBar",
    "MediumTopAppBar",
    "LargeTopAppBar",
    "SectionTitle",
    "SpiritRow",
)
private val trailingComposable = setOf(
    "Column", "Row", "Box", "BoxWithConstraints", "LazyColumn", "LazyRow", "LazyVerticalGrid",
    "Card", "Surface", "Button", "TextButton", "OutlinedButton", "IconButton", "FilledTonalButton",
    "ElevatedButton", "Scaffold", "ModalBottomSheet", "AlertDialog", "BasicAlertDialog",
    "DropdownMenu", "DropdownMenuItem", "AnimatedVisibility", "AnimatedContent", "Crossfade",
    "CompositionLocalProvider", "ProvideTextStyle", "YonababyTheme", "HorizontalPager", "VerticalPager",
    "item", "stickyHeader", "ScalingLazyColumn", "FlowRow", "FlowColumn", "PullToRefreshBox",
    "ListItem", "NavigationBar", "Tab", "TabRow", "ScrollableTabRow", "Badge", "BadgedBox",
    "TooltipBox", "ModalDrawerSheet", "ModalNavigationDrawer", "BottomSheetScaffold",
    "ExposedDropdownMenu", "MaterialTheme", "key",
)
private val composableArguments = setOf(
    "title", "text", "label", "placeholder", "icon", "leadingIcon", "trailingIcon",
    "confirmButton", "dismissButton", "navigationIcon", "actions", "content",
    "floatingActionButton", "snackbarHost", "topBar", "bottomBar", "header", "footer",
    "supportingContent", "prefix", "suffix", "badge", "overlay", "thumbContent",
)
private val shortUiWords = setOf(
    "Kaydet", "Geri", "Sil", "Kapat", "Tamam", "Devam", "Bugün", "Evet", "Hayır",
    "Vazgeç", "Yükle", "Düzenle", "Paylaş", "Ara", "Filtre", "Tümü", "Dualar",
    "Ayetler", "Yazılar", "Zikirler", "İptal", "Gönder", "Seç", "Ekle", "Çıkış",
    "Giriş", "Profil", "Ayarlar", "Favoriler", "Ad", "Soyad", "Başlık", "Yazı",
    "Açıklama", "Parola", "Hafta", "Gün", "Anne", "Bebek", "Doğum", "Yenile",
    "Reklam",
)

internal data class SourceModule(
    val name: String,
    val sourceRoot: Path,
    val sources: List<Path>,
    val resDir: Path,
    val rClass: String,
)
