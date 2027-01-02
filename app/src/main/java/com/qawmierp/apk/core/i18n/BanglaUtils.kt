package com.qawmierp.apk.core.i18n

import com.qawmierp.apk.core.auth.RoleRouter
import java.text.NumberFormat
import java.util.Locale

private val BANGLA_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun toBanglaNumber(input: Any?): String {
    val str = input?.toString() ?: return "০"
    val sb = StringBuilder(str.length)
    for (ch in str) {
        if (ch in '0'..'9') {
            sb.append(BANGLA_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

/** Converts Bengali ('০'..'৯') and Arabic-Indic ('٠'..'٩') digits to ASCII '0'..'9'. */
fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '০'..'৯' -> sb.append('0' + (ch - '০'))
            in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

/** Parses a decimal number typed in ASCII or Bengali digits (e.g. "৮৫.৫" -> 85.5). */
fun parseFlexibleDouble(input: String?): Double? {
    val normalized = input?.trim()?.takeIf { it.isNotEmpty() }
        ?.let(::normalizeDigits)
        ?.replace(",", "")
        ?: return null
    return normalized.toDoubleOrNull()
}

/** Parses an integer typed in ASCII or Bengali digits (e.g. "১২" -> 12). */
fun parseFlexibleInt(input: String?): Int? {
    val normalized = input?.trim()?.takeIf { it.isNotEmpty() }
        ?.let(::normalizeDigits)
        ?.replace(",", "")
        ?: return null
    return normalized.toIntOrNull()
}

/** Keeps ASCII/Bengali digits and at most one decimal point for marks/amount fields. */
fun filterDecimalInput(input: String): String {
    var seenDot = false
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when {
            ch in '0'..'9' || ch in '০'..'৯' -> sb.append(ch)
            ch == '.' && !seenDot -> {
                seenDot = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}

/** Keeps ASCII/Bengali digits only for integer fields (pages, counts). */
fun filterIntegerInput(input: String): String =
    input.filter { it in '0'..'9' || it in '০'..'৯' }

fun formatBanglaCurrency(amount: Double): String {
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
    return "৳ ${toBanglaNumber(formatted)}"
}

fun translateRoleToBangla(role: String?): String {
    return when (RoleRouter.normalize(role)) {
        "super_admin" -> "সুপার এডমিন"
        "admin" -> "এডমিন"
        "muhtamim" -> "মুহতামিম"
        "accountant" -> "হিসাবরক্ষক"
        "office_staff", "staff" -> "অফিস স্টাফ"
        "exam_manager" -> "পরীক্ষা ব্যবস্থাপক"
        "librarian" -> "লাইব্রেরিয়ান"
        "attendance_manager" -> "হাজিরা ব্যবস্থাপক"
        "hr_manager" -> "মানবসম্পদ ব্যবস্থাপক"
        "hifz_teacher", "hifz_supervisor" -> "হিফজ উস্তাদ"
        "teacher", "ustad" -> "উস্তাদ / শিক্ষক"
        "student", "guardian_student" -> "শিক্ষার্থী"
        "parent", "guardian" -> "অভিভাবক"
        // Never leak a raw English role string into the UI.
        else -> "সদস্য"
    }
}
