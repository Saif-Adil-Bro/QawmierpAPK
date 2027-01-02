package com.qawmierp.apk

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Guards against format-placeholder / argument-count mismatches.
 *
 * Android lint cannot check AppStrings.get(...) because it is a custom
 * vararg wrapper. On 2027-01-02 teacher_face_sync_result gained a %5$s
 * placeholder, one call site still passed 4 arguments, and the face
 * camera screen crashed with MissingFormatArgumentException shortly
 * after opening (auto photo-sync in the ViewModel init).
 *
 * This test parses every string resource (en + bn), finds the highest
 * positional placeholder per string, then scans Kotlin call sites of
 * AppStrings.get / stringResource / getString with a literal R.string
 * and asserts each passes at least that many arguments.
 */
class StringFormatContractTest {

    private fun mainDir(): File {
        val candidates = listOf(File("src/main"), File("app/src/main"))
        return candidates.firstOrNull { it.isDirectory }
            ?: fail("src/main not found from ${File(".").absolutePath}").let { candidates[0] }
    }

    @Test
    fun `every formatted string call passes enough arguments`() {
        val main = mainDir()

        // name -> highest positional placeholder index across locales
        val required = mutableMapOf<String, Int>()
        val stringRe = Regex("""<string name="([^"]+)"([^>]*)>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        val placeholderRe = Regex("""%(\d+)\$[a-zA-Z]""")
        main.resolve("res").walkTopDown()
            .filter { it.isFile && it.name.startsWith("strings") && it.extension == "xml" }
            .forEach { file ->
                stringRe.findAll(file.readText()).forEach { m ->
                    val (name, attrs, value) = m.destructured
                    if ("formatted=\"false\"" in attrs) return@forEach
                    val max = placeholderRe.findAll(value)
                        .map { it.groupValues[1].toInt() }.maxOrNull() ?: 0
                    if (max > (required[name] ?: 0)) required[name] = max
                }
            }
        assertTrue("no formatted strings parsed", required.values.any { it > 0 })

        val callRe = Regex("""(AppStrings\.get|stringResource|getString)\(\s*R\.string\.(\w+)""")
        val problems = mutableListOf<String>()
        main.resolve("java").walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val src = file.readText()
                callRe.findAll(src).forEach { m ->
                    val name = m.groupValues[2]
                    val req = required[name] ?: return@forEach
                    if (req == 0) return@forEach
                    // Balanced-paren capture of the call, then count
                    // top-level commas: first segment is R.string.x,
                    // the rest are format arguments.
                    val open = src.indexOf('(', m.range.first)
                    var depth = 0
                    var end = open
                    while (end < src.length) {
                        when (src[end]) {
                            '(' -> depth++
                            ')' -> { depth--; if (depth == 0) break }
                        }
                        end++
                    }
                    val inner = src.substring(open + 1, end)
                    var d = 0
                    var commas = 0
                    for (ch in inner) {
                        when (ch) {
                            '(', '[', '{' -> d++
                            ')', ']', '}' -> d--
                            ',' -> if (d == 0) commas++
                        }
                    }
                    if (commas < req) {
                        problems += "${file.name}: R.string.$name needs $req args, call passes $commas"
                    }
                }
            }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
