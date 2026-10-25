package com.yonababy.core.watchface.localization

import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** Injectable text boundary shared by Android screens and plain Kotlin domain code. */
fun interface StringResolver {
    fun resolve(key: String, arguments: Array<out Any?>): String
}

object LocalizedStrings {
    @Volatile
    var resolver: StringResolver = ClasspathStringResolver()
}

fun localized(key: String, vararg arguments: Any?): String =
    LocalizedStrings.resolver.resolve(key, arguments)

/** Uses the same native resource XML in JVM tests; never initializes an Android Context. */
class ClasspathStringResolver(
    private val resourceFiles: List<String> = listOf("strings.xml", "core_strings.xml"),
) : StringResolver {
    private val strings by lazy {
        buildMap {
            for (file in resourceFiles) {
                val streams = requireNotNull(javaClass.classLoader).getResources(file)
                while (streams.hasMoreElements()) {
                    streams.nextElement().openStream().use { stream ->
                        val factory = DocumentBuilderFactory.newInstance()
                        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                        val nodes = factory.newDocumentBuilder().parse(stream).getElementsByTagName("string")
                        for (index in 0 until nodes.length) {
                            val node = nodes.item(index)
                            val value = node.textContent.removeSurrounding("\"")
                                .replace("\\n", "\n").replace("\\t", "\t")
                                .replace("\\'", "'").replace("\\\"", "\"").replace("\\\\", "\\")
                            put(node.attributes.getNamedItem("name").nodeValue, value)
                        }
                    }
                }
            }
        }
    }

    override fun resolve(key: String, arguments: Array<out Any?>): String {
        val value = requireNotNull(strings[key]) { "Missing localized resource: $key" }
        return if (arguments.isEmpty()) value else String.format(Locale.getDefault(), value, *arguments)
    }
}
