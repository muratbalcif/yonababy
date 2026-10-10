package com.yonababy.tools

import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

fun main(args: Array<String>) {
    val android = argument(args, "--android")?.let(Path::of)
        ?: error("--android yolu gerekli")
    val apply = args.contains("--apply")
    val modules = sourceModules(android)
    val kotlinHits = KotlinSourceScan(modules).collect()
    val xmlHits = xmlHits(modules)
    val translations = readTranslations(android.resolve("tools/resource-refactor/translations.jsonl"))
    val reportDir = android.resolve("build/reports")
    Files.createDirectories(reportDir)

    val catalog = catalog(kotlinHits.filter { it.placement != PlacementKind.MANUAL } + xmlHits, translations)
    if (apply) {
        applyKotlin(kotlinHits, catalog)
        applyXml(xmlHits, catalog)
        writeStrings(modules, catalog)
    }
    val validation = if (apply) validate(modules) else emptyList()
    val unique = (kotlinHits.filter { it.placement != PlacementKind.MANUAL } + xmlHits)
        .map { it.text }
        .distinct()
        .sorted()
    reportDir.resolve("refactor-unique.txt").writeText(unique.joinToString("\n") + "\n")
    reportDir.resolve("refactor-unique.jsonl").writeText(
        unique.joinToString("\n") { org.json.JSONObject().put("tr", it).toString() } + "\n",
    )
    writeReport(reportDir.resolve("refactor-resources.md"), kotlinHits, xmlHits, catalog, translations, validation, apply)
    val manual = kotlinHits.count { it.placement == PlacementKind.MANUAL || catalog.find(it.module, it.text) == null } +
        xmlHits.count { catalog.find(it.module, it.text) == null }
    println("kotlin=${kotlinHits.size} xml=${xmlHits.size} appliedKeys=${catalog.entries.size} manual=$manual")
    if (validation.any { it.startsWith("HATA") }) {
        error(validation.filter { it.startsWith("HATA") }.joinToString("\n"))
    }
}

private data class CatalogEntry(val text: String, val key: String, val english: String, val module: String)

private class Catalog(val entries: List<CatalogEntry>) {
    fun find(module: String, text: String): CatalogEntry? =
        entries.firstOrNull { it.module == module && it.text == text }
}

private fun catalog(hits: List<StringHit>, translations: Map<String, Translation>): Catalog {
    val used = mutableMapOf<String, MutableSet<String>>()
    val entries = hits.groupBy { it.module to it.text }.mapNotNull { (pair, group) ->
        val (module, text) = pair
        val translation = translations[text] ?: return@mapNotNull null
        val feature = if (group.map { it.feature }.distinct().size > 1) "common" else group.first().feature
        val taken = used.getOrPut(module) { mutableSetOf("app_name") }
        val key = uniqueKey(translation.key.ifBlank { suggestedKey(feature, text) }, taken)
        CatalogEntry(text, key, translation.english, module)
    }
    return Catalog(entries)
}

private fun uniqueKey(base: String, used: MutableSet<String>): String {
    val cleaned = base.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_').take(60).ifBlank { "copy" }
    var key = cleaned
    var index = 2
    while (!used.add(key)) {
        key = "${cleaned.take(56)}_$index"
        index += 1
    }
    return key
}

private fun suggestedKey(feature: String, text: String): String {
    commonKeys[text]?.let { return it }
    val slug = text.lowercase().map { char ->
        when (char) {
            'ç' -> 'c'; 'ğ' -> 'g'; 'ı' -> 'i'; 'ö' -> 'o'; 'ş' -> 's'; 'ü' -> 'u'; 'â' -> 'a'; 'î' -> 'i'; 'û' -> 'u'
            else -> char
        }
    }.joinToString("").replace(Regex("[^a-z0-9]+"), "_").trim('_').split('_').filter { it.length > 1 }.take(6).joinToString("_")
    return "${feature}_${slug.ifBlank { "label" }}"
}

private fun applyKotlin(hits: List<StringHit>, catalog: Catalog) {
    val applicable = hits.filter { it.placement != PlacementKind.MANUAL && catalog.find(it.module, it.text) != null }
    applicable.groupBy { it.file }.forEach { (file, fileHits) ->
        var text = file.readText()
        val edits = mutableListOf<Edit>()
        val needsStringResource = fileHits.any { it.placement == PlacementKind.INLINE || it.placement == PlacementKind.HOIST }
        val needsR = fileHits.isNotEmpty()
        fileHits.groupBy { it.braceOffset }.forEach { (brace, grouped) ->
            if (brace != null) {
                val names = linkedMapOf<String, String>()
                grouped.forEach { hit ->
                    val entry = catalog.find(hit.module, hit.text) ?: return@forEach
                    val name = names.getOrPut(entry.key) { valName(entry.key, names.size) }
                    edits += Edit(hit.start, hit.end, name)
                }
                val indent = indentFor(text, brace)
                val declarations = names.entries.joinToString("") { (key, name) ->
                    "\n$indent" + "val $name = stringResource(${rName(fileHits.first())}.string.$key)"
                }
                edits += Edit(brace + 1, brace + 1, declarations)
            } else {
                grouped.forEach { hit ->
                    val entry = catalog.find(hit.module, hit.text) ?: return@forEach
                    val replacement = when (hit.placement) {
                        PlacementKind.INLINE -> "stringResource(${rName(fileHits.first())}.string.${entry.key})"
                        PlacementKind.GET_STRING -> "${hit.getter}(${rName(fileHits.first())}.string.${entry.key})"
                        else -> return@forEach
                    }
                    edits += Edit(hit.start, hit.end, replacement)
                }
            }
        }
        edits.sortedByDescending { it.start }.forEach { edit ->
            text = text.substring(0, edit.start) + edit.replacement + text.substring(edit.end)
        }
        text = addImports(text, fileHits.first(), needsR, needsStringResource)
        file.writeText(text)
    }
}

private data class Edit(val start: Int, val end: Int, val replacement: String)

private fun rName(hit: StringHit): String = hit.rClass.substringBeforeLast(".R").let { pkg ->
    if (packageOf(hit.file.readText()) == pkg) "R" else "R"
}

private fun valName(key: String, index: Int): String {
    val camel = key.split('_').filter { it.isNotBlank() }.mapIndexed { part, word ->
        if (part == 0) word else word.replaceFirstChar { it.uppercase() }
    }.joinToString("").replaceFirstChar { it.lowercase() }
    val base = "copy" + camel.replaceFirstChar { it.uppercase() }
    return if (index == 0) base else "$base$index"
}

private fun indentFor(text: String, brace: Int): String {
    val lineStart = text.lastIndexOf('\n', brace).let { if (it < 0) 0 else it + 1 }
    val base = text.substring(lineStart, brace).takeWhile { it == ' ' || it == '\t' }
    return base + "    "
}

private fun addImports(text: String, hit: StringHit, needsR: Boolean, needsStringResource: Boolean): String {
    val imports = mutableListOf<String>()
    if (needsStringResource && !text.contains("import androidx.compose.ui.res.stringResource")) {
        imports += "import androidx.compose.ui.res.stringResource"
    }
    val rImport = "import ${hit.rClass.substringBeforeLast(".R")}.R"
    val samePackage = packageOf(text) == hit.rClass.substringBeforeLast(".R")
    if (needsR && !samePackage && !text.contains(rImport)) imports += rImport
    if (imports.isEmpty()) return text
    val pkg = Regex("""(?m)^package .+\r?\n""").find(text)
    val at = pkg?.range?.endInclusive?.plus(1) ?: 0
    return text.substring(0, at) + "\n" + imports.joinToString("\n") + "\n" + text.substring(at)
}

private fun packageOf(text: String): String =
    Regex("""^package\s+([\w.]+)""").find(text)?.groupValues?.get(1).orEmpty()

private fun applyXml(hits: List<StringHit>, catalog: Catalog) {
    hits.filter { catalog.find(it.module, it.text) != null }.groupBy { it.file }.forEach { (file, fileHits) ->
        var text = file.readText()
        fileHits.forEach { hit ->
            val entry = catalog.find(hit.module, hit.text) ?: return@forEach
            val attribute = hit.detail
            text = text.replace("""$attribute="${escapeXmlAttr(hit.text)}"""", """$attribute="@string/${entry.key}"""")
        }
        file.writeText(text)
    }
}

private fun writeStrings(modules: List<SourceModule>, catalog: Catalog) {
    catalog.entries.groupBy { it.module }.forEach { (moduleName, entries) ->
        val module = modules.first { it.name == moduleName }
        writeLocale(module.resDir.resolve("values/strings.xml"), entries) { it.text }
        writeLocale(module.resDir.resolve("values-en/strings.xml"), entries) { it.english }
    }
}

private fun writeLocale(file: Path, entries: List<CatalogEntry>, value: (CatalogEntry) -> String) {
    val existing = if (file.exists()) file.readText() else """<resources>
    <string name="app_name">Yonababy</string>
</resources>
"""
    val present = Regex("""name="([^"]+)"""").findAll(existing).map { it.groupValues[1] }.toSet()
    val fresh = entries.filter { it.key !in present }
    if (fresh.isEmpty() && file.exists()) return
    val body = fresh.joinToString("\n") { entry ->
        """    <string name="${entry.key}">${xmlEscape(value(entry))}</string>"""
    }
    val updated = if (existing.contains("</resources>")) {
        existing.replace("</resources>", body + "\n</resources>\n")
    } else {
        "<resources>\n$body\n</resources>\n"
    }
    Files.createDirectories(file.parent)
    file.writeText(updated.trimEnd() + "\n")
}

private fun xmlEscape(value: String): String = value
    .replace("\\", "\\\\")
    .replace("\n", "\\n")
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace("'", "\\'")
    .replace("\"", "\\\"")
    .replace("%", "%%")

private fun escapeXmlAttr(value: String): String = value.replace("&", "&amp;").replace("\"", "&quot;")

private fun validate(modules: List<SourceModule>): List<String> {
    val notes = mutableListOf<String>()
    modules.forEach { module ->
        val trFile = module.resDir.resolve("values/strings.xml")
        val enFile = module.resDir.resolve("values-en/strings.xml")
        if (!trFile.exists()) return@forEach
        val tr = parseStrings(trFile)
        val en = if (enFile.exists()) parseStrings(enFile) else emptyMap()
        tr.forEach { (key, value) ->
            if (value.isBlank()) notes += "HATA ${module.name} boş kaynak: $key"
            val english = en[key]
            if (english == null) notes += "HATA ${module.name} İngilizce eksik: $key"
            else if (english.any { it in "çğıöşüÇĞİÖŞÜ" }) notes += "HATA ${module.name} İngilizce kaynakta Türkçe karakter: $key"
            val trFormats = formats(value)
            val enFormats = english?.let(::formats)
            if (english != null && trFormats != enFormats) {
                notes += "HATA ${module.name} biçim parametresi uyuşmuyor: $key"
            }
        }
        en.keys.filter { it !in tr }.forEach { notes += "HATA ${module.name} yalnızca İngilizce anahtar: $it" }
        val duplicates = tr.keys.groupingBy { it }.eachCount().filter { it.value > 1 }
        duplicates.forEach { (key, count) -> notes += "HATA ${module.name} yinelenen anahtar: $key ($count)" }
        val referenced = referencedKeys(module)
        tr.keys.filter { it !in referenced && it != "app_name" }.forEach { key ->
            notes += "UYARI ${module.name} kullanılmayan kaynak: $key"
        }
    }
    return notes
}

private fun parseStrings(file: Path): Map<String, String> {
    val factory = DocumentBuilderFactory.newInstance()
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    val document = factory.newDocumentBuilder().parse(file.toFile())
    val nodes = document.getElementsByTagName("string")
    val values = linkedMapOf<String, String>()
    for (index in 0 until nodes.length) {
        val node = nodes.item(index)
        val name = node.attributes?.getNamedItem("name")?.nodeValue ?: continue
        values[name] = node.textContent.orEmpty()
    }
    return values
}

private fun formats(value: String): Set<String> =
    Regex("""%(?:\d+\$)?[sd]""").findAll(value).map { it.value }.toSet()

private fun referencedKeys(module: SourceModule): Set<String> {
    val keys = mutableSetOf<String>()
    val pattern = Regex("""(?:R\.string\.|@string/)([A-Za-z0-9_]+)""")
    val root = module.sourceRoot.parent
    if (!root.exists()) return keys
    Files.walk(root).use { stream ->
        stream.filter { Files.isRegularFile(it) }.forEach { file ->
            val name = file.fileName.toString()
            if (name.endsWith(".kt") || name.endsWith(".xml")) {
                pattern.findAll(file.readText()).forEach { keys += it.groupValues[1] }
            }
        }
    }
    return keys
}

private fun writeReport(
    file: Path,
    kotlinHits: List<StringHit>,
    xmlHits: List<StringHit>,
    catalog: Catalog,
    translations: Map<String, Translation>,
    validation: List<String>,
    apply: Boolean,
) {
    val applied = kotlinHits.count { it.placement != PlacementKind.MANUAL && catalog.find(it.module, it.text) != null } +
        xmlHits.count { catalog.find(it.module, it.text) != null }
    val manual = (kotlinHits.filter { it.placement == PlacementKind.MANUAL } +
        kotlinHits.filter { it.placement != PlacementKind.MANUAL && it.text !in translations } +
        xmlHits.filter { catalog.find(it.module, it.text) == null })
        .distinctBy { "${it.file}:${it.line}:${it.text}" }
    val missingEnglish = kotlinHits.map { it.text }.distinct().filter { it !in translations }
    val lines = buildString {
        appendLine("# Kaynak tarama raporu")
        appendLine()
        appendLine(if (apply) "Mod: dönüşüm uygulandı." else "Mod: yalnız tarama.")
        appendLine()
        appendLine("- Kotlin adayı: ${kotlinHits.size}")
        appendLine("- XML adayı: ${xmlHits.size}")
        appendLine("- Yazılan anahtar: ${catalog.entries.size}")
        appendLine("- Uygulanan yer: $applied")
        appendLine("- Manuel inceleme: ${manual.size}")
        appendLine("- Çevirisi olmayan metin: ${missingEnglish.size}")
        appendLine()
        appendLine("## Doğrulama")
        if (validation.isEmpty()) appendLine("Kaynak doğrulaması temiz.")
        validation.forEach { appendLine("- $it") }
        appendLine()
        appendLine("## Manuel inceleme")
        manual.take(400).forEach { hit ->
            val where = hit.file.fileName
            appendLine("- `$where:${hit.line}` ${hit.detail}: ${hit.text.replace("\n", " ").take(140)}")
        }
        if (manual.size > 400) appendLine("- … ${manual.size - 400} kayıt daha")
    }
    file.writeText(lines)
}

private data class Translation(val key: String, val english: String)

private fun readTranslations(file: Path): Map<String, Translation> {
    if (!file.exists()) return emptyMap()
    return file.readText().lineSequence().filter { it.isNotBlank() }.associate { line ->
        val row = org.json.JSONObject(line)
        row.getString("tr") to Translation(row.getString("key"), row.getString("en"))
    }
}

private fun xmlHits(modules: List<SourceModule>): List<StringHit> {
    val pattern = Regex("""android:(text|title|summary|contentDescription|label)="([^"@][^"]*)"""")
    return modules.flatMap { module ->
        val manifest = module.sourceRoot.parent.resolve("AndroidManifest.xml")
        val files = buildList {
            if (module.resDir.exists()) {
                addAll(
                    Files.walk(module.resDir).use { stream ->
                        stream.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".xml") }.toList()
                    },
                )
            }
            if (manifest.exists()) add(manifest)
        }
        files.flatMap { file ->
            val text = file.readText()
            pattern.findAll(text).map { match ->
                val value = match.groupValues[2].replace("&quot;", "\"").replace("&amp;", "&")
                StringHit(
                    file = file,
                    module = module.name,
                    rClass = module.rClass,
                    line = text.substring(0, match.range.first).count { it == '\n' } + 1,
                    start = match.range.first,
                    end = match.range.last + 1,
                    text = value,
                    feature = featureOf(file.toString()),
                    placement = PlacementKind.INLINE,
                    detail = "android:${match.groupValues[1]}",
                )
            }.toList()
        }
    }.filter { looksLikeCopy(it.text) || it.detail == "android:label" }
}

private fun sourceModules(android: Path): List<SourceModule> {
    fun module(name: String, sourceRoot: String, res: String, rClass: String) = SourceModule(
        name = name,
        sourceRoot = android.resolve(sourceRoot),
        sources = kotlinFiles(android.resolve(sourceRoot)),
        resDir = android.resolve(res),
        rClass = rClass,
    )
    return listOf(
        module("app", "app/src/main/java", "app/src/main/res", "com.yonababy.app.R"),
        module("wear", "wear/src/main/java", "wear/src/main/res", "com.yonababy.wear.R"),
        module("designsystem", "core/designsystem/src/main/java", "core/designsystem/src/main/res", "com.yonababy.core.designsystem.R"),
        module("watchface", "core/watchface/src/main/java", "core/watchface/src/main/res", "com.yonababy.core.watchface.R"),
    )
}

private fun kotlinFiles(root: Path): List<Path> {
    if (!root.exists()) return emptyList()
    return Files.walk(root).use { stream ->
        stream.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".kt") }.toList()
    }
}

private fun argument(args: Array<String>, name: String): String? {
    val index = args.indexOf(name)
    return if (index >= 0 && index + 1 < args.size) args[index + 1] else null
}

private val commonKeys = mapOf(
    "Kaydet" to "common_save",
    "Geri" to "common_back",
    "İptal" to "common_cancel",
    "Vazgeç" to "common_dismiss",
    "Tamam" to "common_ok",
    "Devam" to "common_continue",
    "Kapat" to "common_close",
    "Sil" to "common_delete",
    "Tekrar dene" to "common_retry",
    "Bugün" to "common_today",
    "Yükleniyor" to "common_loading",
    "Evet" to "common_yes",
    "Hayır" to "common_no",
    "Düzenle" to "common_edit",
    "Paylaş" to "common_share",
    "Gönder" to "common_send",
    "Ekle" to "common_add",
    "Ara" to "common_search",
    "Tümü" to "common_all",
    "Reklam" to "ads_attribution",
)
