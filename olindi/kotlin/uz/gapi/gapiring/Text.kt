package uz.gapi.gapiring

/** Roles and manners by name, and the text front: punctuation, sound tags, the role and manner in front of the text. */
object Speech {
    /** assistant: a lively helper (with hesitant = true it hesitates a little, as people do); assistant_formal: the same
     *  helper in an even, measured delivery; narrator: reads a longer text aloud, its manner is the genre. */
    val ROLES: Map<String, String> = linkedMapOf("operator" to "①", "assistant" to "③", "assistant_formal" to "④", "emotional" to "②", "narrator" to "⑺")
    private val MANNERS: Map<String, String> = mapOf(
        "calm" to "⑤", "neutral" to "⑲", "warm" to "⑳", "cheerful" to "⑴", "empathetic" to "⑵",
        "dictation" to "⑶", "persuasive" to "⑷", "brisk" to "⑸", "soothing" to "⑹", "angry" to "⑬",
        "upset" to "⑮", "irritated" to "⑫", "worried" to "⑭", "tired" to "⑰", "sceptical" to "⑯",
        "confused" to "⑩", "hurried" to "⑪", "joking" to "⑦", "grateful" to "⑧", "curious" to "⑨",
        "friendly" to "⑥", "elderly" to "⑱",
        "serious" to "⑻", "book" to "⑼", "article" to "⑽", "news" to "⑾", "tale" to "⑿",
    )

    /** The manners each role speaks in: ROLE_MANNERS["emotional"] = angry, upset, ... */
    val ROLE_MANNERS: Map<String, List<String>> = linkedMapOf(
        "operator" to listOf("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "persuasive", "brisk", "serious"),
        "assistant" to listOf("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing", "serious"),
        "assistant_formal" to listOf("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing", "serious"),
        "narrator" to listOf("book", "article", "news", "tale"),
        "emotional" to listOf("angry", "upset", "irritated", "worried", "tired", "sceptical", "confused", "hurried", "joking",
            "grateful", "curious", "friendly", "calm", "elderly"),
    )
    val VOICES: List<String> = listOf("f1", "m1")
    /** The manner a role speaks in when none is given. */
    fun defaultManner(role: String): String = if (role == "narrator") "book" else "neutral"
    val PACES: Map<String, String> = linkedMapOf("slow" to "⒀", "fast" to "⒁")
    private val PACED = listOf("neutral", "warm", "cheerful", "calm")
    /** The manners a pace goes with, by role (the narrator: a slow article, fast news). */
    val PACE_MANNERS: Map<String, Map<String, List<String>>> = linkedMapOf(
        "operator" to mapOf("slow" to PACED + "persuasive", "fast" to PACED + "persuasive"),
        "assistant" to mapOf("slow" to PACED, "fast" to PACED),
        "assistant_formal" to mapOf("slow" to PACED, "fast" to PACED),
        "narrator" to mapOf("slow" to listOf("article"), "fast" to listOf("news")),
    )
    private const val SERIOUS = "⑻"
    private const val HESITANT = "⒂"
    private val SERIOUS_GENRES = listOf("article", "news")
    private val HESITANT_MANNERS = listOf("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing")

    /** How a text is spoken: the symbols in front of it and the size of a piece of a longer text, in characters. */
    class Style(val tags: String, val limit: Int = 150, val hard: Int = 240)

    /** One optional mark at a time: [pace] "slow" or "fast"; [serious]: the narrator's article and news in a serious
     *  tone (the other roles have the manner "serious"); [hesitant]: the lively assistant with small hesitations. */
    fun style(role: String = "assistant", manner: String? = null, pace: String? = null, serious: Boolean = false, hesitant: Boolean = false): Style {
        val tags = tagsFor(role, manner, pace, serious, hesitant)
        return if (role == "narrator") Style(tags, 280, 340) else Style(tags)
    }

    private val EVENTS = mapOf("[laugh]" to "§", "[pause]" to "¦", "[breath]" to "¶", "[sigh]" to "¤")
    // the last seven: Uzbek o' and g' as phone keyboards and editors write them, read as the plain apostrophe
    private val MAP = mapOf('…' to "...", '«' to "", '»' to "", '"' to "", '“' to "", '”' to "", '„' to "", '(' to "", ')' to "",
        ':' to ",", ';' to ",", '\u02BB' to "'", '\u02BC' to "'", '\u2018' to "'", '\u2019' to "'", '\u2032' to "'", '\u02B9' to "'", '`' to "'")
    // Unicode white space spelt out: the inline flag (?U) of desktop Java does not exist in Android's regular expressions
    // (ICU), where it throws when the pattern is compiled; the plain white-space class differs between the two as well.
    private const val WS = "[\\t\\n\\u000B\\f\\r\\u0085\\p{Z}]"
    private val DASH = Regex("$WS+[—–\\-]$WS+|[—–]")
    private val COMMAS = Regex(",($WS*,)+")
    private val BEFORE_MARK = Regex("$WS+([,.!?])")
    private val SPACES = Regex("$WS+")
    private val EVENT = Regex("$WS*(\\[(?:laugh|pause|breath|sigh)\\])$WS*")

    // Cutting a longer text: white space spelt out, the same list in the Python, JavaScript and Swift runtimes
    private const val CUT_WS = "[ \\t\\n\\u000B\\f\\r\\u0085\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000]"
    private val SENTENCE = Regex("([.!?\\u2026])[\"\\u201D\\u00BB)]*$CUT_WS+|\\n+")
    private val CLAUSE = Regex("([,;:])$CUT_WS+|$CUT_WS+[\\u2014\\u2013\\-]$CUT_WS+")
    private val TRIM = Regex("^$CUT_WS+|$CUT_WS+\$")
    private val TAIL = Regex("[,;:]+\$")

    private fun size(s: String) = s.codePointCount(0, s.length)

    /** The text between the matches; a closing mark stays with what it closes. */
    private fun cut(pattern: Regex, text: String): List<String> {
        val out = ArrayList<String>()
        var start = 0
        for (m in pattern.findAll(text)) {
            out.add(text.substring(start, m.range.first + if (m.groups[1] != null) 1 else 0))
            start = m.range.last + 1
        }
        out.add(text.substring(start))
        return out
    }

    /** The pieces a longer text is spoken in: the model speaks one sentence or a short paragraph well and loses the
     *  thread on more. Sentences are packed into pieces of at most [limit] characters (code points); a text within the
     *  limit stays whole; one sentence longer than [hard] is cut at its commas. */
    fun splitText(text: String, limit: Int = 150, hard: Int = 240): List<String> {
        val whole = TRIM.replace(text, "")
        if (size(whole) <= limit) return if (whole.isEmpty()) emptyList() else listOf(whole)
        val sentences = ArrayList<String>()
        for (raw in cut(SENTENCE, whole)) {
            val s = TRIM.replace(raw, "")
            if (s.isEmpty()) continue
            if (size(s) <= hard) { sentences.add(s); continue }
            val clauses = cut(CLAUSE, s).map { TRIM.replace(it, "") }.filter { it.isNotEmpty() }
            var part = ""
            for ((i, c) in clauses.withIndex()) {
                val clause = if (i < clauses.size - 1) TAIL.replace(c, "") else c
                if (part.isNotEmpty() && size(part) + 2 + size(clause) > limit) { sentences.add(part); part = clause }
                else part = if (part.isEmpty()) clause else "$part, $clause"
            }
            if (part.isNotEmpty()) sentences.add(part)
        }
        val pieces = ArrayList<String>()
        for (s in sentences) {
            if (pieces.isNotEmpty() && size(pieces.last()) + 1 + size(s) <= limit) pieces[pieces.size - 1] = pieces.last() + " " + s
            else pieces.add(s)
        }
        return pieces
    }

    fun tagsFor(role: String, manner: String? = null, pace: String? = null, serious: Boolean = false, hesitant: Boolean = false): String {
        val m = manner ?: defaultManner(role)
        require(ROLE_MANNERS[role]?.contains(m) == true) { "role/manner $role/$m: see Speech.ROLE_MANNERS" }
        require((if (pace != null) 1 else 0) + (if (serious) 1 else 0) + (if (hesitant) 1 else 0) <= 1) { "pace, serious and hesitant do not combine: give one of them" }
        var tags = ROLES.getValue(role) + MANNERS.getValue(m)
        if (pace != null) {
            require(PACE_MANNERS[role]?.get(pace)?.contains(m) == true) { "pace $pace with $role/$m: see Speech.PACE_MANNERS" }
            tags += PACES.getValue(pace)
        }
        if (serious) {
            require(role == "narrator" && m in SERIOUS_GENRES) { "serious = true is for the narrator's article and news; the other roles take the manner \"serious\"" }
            tags += SERIOUS
        }
        if (hesitant) {
            require(role == "assistant" && m in HESITANT_MANNERS) { "hesitant = true is for the role \"assistant\"" }
            tags += HESITANT
        }
        return tags
    }

    fun pocketText(text: String, tags: String = ""): String {
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(MAP[c] ?: c.toString())
        var t = DASH.replace(sb, ", ")
        t = BEFORE_MARK.replace(COMMAS.replace(t, ","), "$1")
        t = t.split(SPACES).filter { it.isNotEmpty() }.joinToString(" ")
        t = EVENT.replace(t) { EVENTS.getValue(it.groupValues[1]) }
        return tags + t.trim()
    }

    /** The text the tokenizer gets: the text front, closed with a full stop when it has no closing mark. */
    fun full(text: String, tags: String): String {
        val t = pocketText(text, tags)
        return if (t.isNotEmpty() && t.last() in ".!?…") t else "$t."
    }

    fun words(text: String): Int = text.split(SPACES).count { it.isNotEmpty() }
}
