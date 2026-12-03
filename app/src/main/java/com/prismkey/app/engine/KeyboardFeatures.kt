package com.prismkey.app.engine

import java.text.DecimalFormat
import kotlin.math.abs

enum class AppContextMode {
    CHAT,
    PRODUCTIVITY,
    GENERAL
}

object KeyboardFeatures {

    private val mathRegex = Regex("""([0-9]+(?:\.[0-9]+)?(?:\s*[+\-*/×÷]\s*[0-9]+(?:\.[0-9]+)?)+)=$""")
    private val spaceRegex = Regex("""\s+""")

    // 1. App-Aware Context Detection
    fun detectAppContext(packageName: String?): AppContextMode {
        if (packageName.isNullOrBlank()) return AppContextMode.GENERAL
        val lower = packageName.lowercase()
        return when {
            listOf("messenger", "telegram", "viber", "whatsapp", "instagram", "facebook", "line", "discord")
                .any { lower.contains(it) } -> AppContextMode.CHAT
            listOf("gmail", "mail", "docs", "notes", "keep", "notion", "slack", "office", "word")
                .any { lower.contains(it) } -> AppContextMode.PRODUCTIVITY
            else -> AppContextMode.GENERAL
        }
    }

    // 2. Inline Math Calculator (e.g. "15000*3=" -> "45,000")
    fun evaluateInlineMath(textBeforeCursor: String): Pair<Int, String>? {
        if (!textBeforeCursor.endsWith("=")) return null
        val exprMatch = mathRegex.find(textBeforeCursor) ?: return null

        val fullMatch = exprMatch.value
        val rawExpr = exprMatch.groupValues[1]
            .replace("×", "*")
            .replace("÷", "/")
            .replace(spaceRegex, "")

        return try {
            val result = evalSimpleExpression(rawExpr)
            val formatted = if (abs(result - result.toLong()) < 1e-9) {
                DecimalFormat("#,###").format(result.toLong())
            } else {
                DecimalFormat("#,###.##").format(result)
            }
            Pair(fullMatch.length, formatted)
        } catch (e: Exception) {
            null
        }
    }

    private fun evalSimpleExpression(expr: String): Double {
        var pos = 0
        fun parseFactor(): Double {
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
            return expr.substring(start, pos).toDouble()
        }
        fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Div0")
                        x /= d
                    }
                    else -> return x
                }
            }
            return x
        }
        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }
        return parseExpression()
    }

    // 3. Burglish -> Burmese Smart Transliteration Dictionary
    private val burglishMap = mapOf(
        "mingalaba" to "မင်္ဂလာပါ",
        "mingalarpar" to "မင်္ဂလာပါ",
        "naykaunglar" to "နေကောင်းလား",
        "naykaung" to "နေကောင်း",
        "kyaezu" to "ကျေးဇူး",
        "kyayzu" to "ကျေးဇူး",
        "kyaezubar" to "ကျေးဇူးပါ",
        "hote" to "ဟုတ်",
        "hotekae" to "ဟုတ်ကဲ့",
        "ok" to "အိုကေ",
        "bylolal" to "ဘယ်လိုလဲ",
        "bylol" to "ဘယ်လိုလဲ",
        "baloknelal" to "ဘာလုပ်နေလဲ",
        "sarpyibylar" to "စားပြီးပြီလား",
        "sarpyibi" to "စားပြီးပြီ",
        "ya" to "ရတယ်",
        "yatal" to "ရတယ်",
        "mayabu" to "မရဘူး",
        "thi" to "သိတယ်",
        "mathibu" to "မသိဘူး",
        "chit" to "ချစ်တယ်",
        "kaung" to "ကောင်းတယ်",
        "kaungtal" to "ကောင်းတယ်",
        "khana" to "ခဏ",
        "khanasount" to "ခဏစောင့်",
        "lanel" to "လာနေပြီ",
        "pyan" to "ပြန်",
        "thwar" to "သွား",
        "myanmar" to "မြန်မာ",
        "yangon" to "ရန်ကုန်",
        "mandalay" to "မန္တလေး",
        "nay" to "နေ",
        "naykaungbar" to "နေကောင်းပါတယ်",
        "kyaungbar" to "ကောင်းပါတယ်",
        "thankyou" to "ကျေးဇူးတင်ပါတယ်",
        "kyaezutinbar" to "ကျေးဇူးတင်ပါတယ်",
        "sorry" to "စိတ်မကောင်းပါဘူး",
        "tawbaung" to "တောင်းပန်ပါတယ်",
        "tawbanbar" to "တောင်းပန်ပါတယ်",
        "bye" to "နောက်မှတွေ့မယ်",
        "bar" to "ပါ",
        "par" to "ပါ",
        "lar" to "လား",
        "ma" to "မ",
        "nga" to "ငါ",
        "nin" to "ရှင်",
        "kha" to "ခင်ဗျာ",
        "khinbya" to "ခင်ဗျာ",
        "shin" to "ရှင်",
        "ahpar" to "အဖေ",
        "amay" to "အမေ",
        "kyaw" to "ကျော်",
        "thant" to "သန့်",
        "lay" to "လေး",
        "nay kg" to "နေကောင်း",
        "shop" to "ဆိုင်",
        "sai" to "ဆိုင်",
        "pyee" to "ပြည်",
        "kyat" to "ကျပ်",
        "lakh" to "သိန်း",
        "thaung" to "ထောင်",
        "thone" to "သောင်း",
        "price" to "ဈေးနှုန်း",
        "zay" to "ဈေး",
        "yin" to "ရင်",
        "tr" to "တယ်",
        "tal" to "တယ်",
        "tae" to "တဲ့"
    )

    fun getBurglishSuggestions(currentWord: String): List<String> {
        val lower = currentWord.lowercase().trim()
        if (lower.length < 2) return emptyList()
        val exact = burglishMap[lower]
        val prefixMatches = burglishMap.entries
            .filter { it.key.startsWith(lower) && it.value != exact }
            .map { it.value }
            .distinct()
            .take(2)
        return listOfNotNull(exact) + prefixMatches
    }

    // 4. Zawgyi detection & conversion to Unicode
    //
    // Detection must be STRICT: ordinary Unicode text (e.g. "နေကောင်း", "မောင့်") must never be
    // treated as Zawgyi, otherwise it gets scrambled. Only things that cannot occur in Unicode count:
    //  - Zawgyi-only code points (U+1060..U+1097)
    //  - the vowel sign E (U+1031) that is NOT written after a consonant / medial (Zawgyi stores it first)
    //  - U+1039 not followed by a consonant (in Zawgyi it is the asat, in Unicode it is the virama)
    private val zgOnlyChars = Regex("[\\u1060-\\u1097]")
    private val zgFloatingE = Regex("(?<![\\u1000-\\u1021\\u1025\\u1027\\u103B-\\u103F])\\u1031")
    private val zgAsat = Regex("\\u1039(?![\\u1000-\\u1021])")

    fun isLikelyZawgyi(text: String): Boolean {
        if (text.none { it in '\u1000'..'\u109F' }) return false
        return zgOnlyChars.containsMatchIn(text) ||
            zgFloatingE.containsMatchIn(text) ||
            zgAsat.containsMatchIn(text)
    }

    // [E][ra-medial]*  consonant  [ya-pin | wa | ha]*
    private val zgSyllable = Regex(
        "(\\u1031)?([\\u103B\\u103C\\u107E-\\u1084]*)([\\u1000-\\u1021\\u1025\\u1027\\u103F])([\\u103A\\u107D\\u103D\\u103E\\u108A]*)"
    )

    private fun mapZawgyiChars(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '\u1039' -> sb.append('\u103A')            // asat
                '\u103A', '\u107D' -> sb.append('\u103B') // ya-pin
                '\u103B', '\u103C', in '\u107E'..'\u1084' -> sb.append('\u103C') // ya-yit / ra
                '\u1033' -> sb.append('\u102F')
                '\u1034' -> sb.append('\u1030')
                '\u105A' -> sb.append("\u102B\u103A")
                '\u108A' -> sb.append("\u103D\u103E")
                '\u108F' -> sb.append('\u1014')
                '\u1090' -> sb.append('\u101B')
                '\u106A' -> sb.append('\u1009')
                '\u106B' -> sb.append('\u100A')
                '\u1094', '\u1095' -> sb.append('\u1037')
                '\u1060' -> sb.append("\u1039\u1000")
                '\u1061' -> sb.append("\u1039\u1001")
                '\u1062' -> sb.append("\u1039\u1002")
                '\u1063' -> sb.append("\u1039\u1003")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun convertZawgyiToUnicode(input: String): String {
        if (!isLikelyZawgyi(input)) return input
        val sb = StringBuilder(input.length + 8)
        var last = 0
        for (m in zgSyllable.findAll(input)) {
            sb.append(mapZawgyiChars(input.substring(last, m.range.first)))
            val hasE = m.groupValues[1].isNotEmpty()
            val hasRa = m.groupValues[2].isNotEmpty()
            val cons = m.groupValues[3]
            val after = m.groupValues[4]
            val ya = after.any { it == '\u103A' || it == '\u107D' }
            val wa = after.any { it == '\u103D' || it == '\u108A' }
            val ha = after.any { it == '\u103E' || it == '\u108A' }
            sb.append(cons)
            if (ya) sb.append('\u103B')
            if (hasRa) sb.append('\u103C')
            if (wa) sb.append('\u103D')
            if (ha) sb.append('\u103E')
            if (hasE) sb.append('\u1031')
            last = m.range.last + 1
        }
        sb.append(mapZawgyiChars(input.substring(last)))
        return sb.toString()
    }
}
