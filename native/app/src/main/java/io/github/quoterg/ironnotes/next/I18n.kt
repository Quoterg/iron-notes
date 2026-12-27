package io.github.quoterg.ironnotes.next

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/**
 * The web app's strings (assets/strings.json, generated from src/lib/i18n.ts, strings-later.ts and
 * lang/sv.ts by src/lib/native-strings.test.ts) with the same `t()` as the web: the Swedish pack
 * first when the language is Swedish, English otherwise, the key itself as a last resort; `{name}`
 * placeholders replaced. Exercise, category and measure names are the user's data: only the starter
 * library's English names get a Swedish name (unless "gym English" is on), as on the web.
 */
class I18n internal constructor(
    private val en: Map<String, String>,
    private val sv: Map<String, String>,
    private val enTypes: Map<String, String>,
    private val svTypes: Map<String, String>,
    private val svNames: Map<String, Map<String, String>>,
) {
    /** "en" or "sv". */
    @Volatile var lang: String = "en"
    @Volatile var gymEnglish: Boolean = false

    fun t(key: String, vararg vars: Pair<String, Any>): String {
        var s = (if (lang == "sv") sv[key] else null) ?: en[key] ?: key
        for ((k, v) in vars) s = s.replaceFirst("{$k}", v.toString())
        return s
    }

    /** A count with its noun (i18n.ts `tn`): `one` for exactly 1, else `many`: "1 set", "3 sets". */
    fun tn(one: String, many: String, n: Int): String = t(if (n == 1) one else many, "n" to n)

    /**
     * A stored name as shown: the Swedish starter name in Swedish for categories and body measures (the
     * tables are keyed in lower case, as i18n.ts `shown`). Exercise names stay English in every language
     * (owner's choice, 2026-11-15).
     */
    fun shown(table: String, name: String): String =
        if (lang == "sv" && table != "exercises") svNames[table]?.get(name.lowercase()) ?: name else name

    /** An exercise type's name in the current language (web: packTypes, English from the later table). */
    fun typeName(type: String): String = (if (lang == "sv") svTypes[type] else null) ?: enTypes[type] ?: type

    /** Decimal comma in Swedish (display only; inputs and exports keep `.`). */
    val decimalComma: Boolean get() = lang == "sv"

    /**
     * The language's locale, for dates and sorting. English on a phone set to another language must not show that
     * language's month names ("tors 12 nov." under English text).
     */
    val locale: Locale get() = when {
        lang == "sv" -> SV
        Locale.getDefault().language == "en" -> Locale.getDefault()
        else -> Locale.UK
    }

    companion object {
        private val SV = Locale("sv", "SE")

        /** The phone's language when the setting is Auto: Swedish for sv, English otherwise. */
        fun detect(): String = if (Locale.getDefault().language == "sv") "sv" else "en"

        fun load(context: Context): I18n {
            val root = context.assets.open("strings.json").bufferedReader().use { JSONObject(it.readText()) }
            fun JSONObject.toMap(): Map<String, String> = keys().asSequence().associateWith { getString(it) }
            val sv = root.getJSONObject("sv")
            return I18n(
                en = root.getJSONObject("en").toMap(),
                enTypes = root.getJSONObject("enTypes").toMap(),
                sv = sv.getJSONObject("strings").toMap(),
                svTypes = sv.getJSONObject("types").toMap(),
                svNames = listOf("exercises", "categories", "metrics").associateWith { sv.getJSONObject(it).toMap() },
            ).also { it.lang = detect() }
        }
    }
}
