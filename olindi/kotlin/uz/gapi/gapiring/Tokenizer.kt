package uz.gapi.gapiring

import org.json.JSONObject

/** The Unigram tokenizer of tokenizer.json (added tokens first, "▁" word marks, Viterbi, byte fallback): the same ids as
 *  the Python runtime gives. */
class Tokenizer(json: JSONObject) {
    private val pieces = HashMap<String, Pair<Int, Double>>()
    private val bytes = IntArray(256) { -1 }
    private val added: List<Pair<String, Int>>
    private val unkId: Int
    private val unkScore: Double
    private val maxLen: Int

    init {
        val model = json.getJSONObject("model")
        val vocab = model.getJSONArray("vocab")
        var min = Double.POSITIVE_INFINITY
        var longest = 1
        for (i in 0 until vocab.length()) {
            val row = vocab.getJSONArray(i)
            val piece = row.getString(0)
            val score = row.getDouble(1)
            pieces[piece] = i to score
            if (score < min) min = score
            longest = maxOf(longest, piece.codePointCount(0, piece.length))
        }
        unkScore = min - 10
        maxLen = longest
        unkId = model.getInt("unk_id")
        val tokens = json.getJSONArray("added_tokens")
        added = (0 until tokens.length()).map { tokens.getJSONObject(it).let { t -> t.getString("content") to t.getInt("id") } }
            .sortedByDescending { it.first.length }
        for (b in 0 until 256) pieces["<0x%02X>".format(java.util.Locale.ROOT, b)]?.let { bytes[b] = it.first }
    }

    private fun viterbi(word: String): List<Int> {
        val starts = ArrayList<Int>()          // UTF-16 offset of every code point, then the end
        var o = 0
        while (o < word.length) { starts.add(o); o += Character.charCount(word.codePointAt(o)) }
        starts.add(word.length)
        val n = starts.size - 1
        val best = DoubleArray(n + 1) { Double.NEGATIVE_INFINITY }
        val backFrom = IntArray(n + 1)
        val backId = IntArray(n + 1)
        best[0] = 0.0
        for (i in 0 until n) {
            if (best[i] == Double.NEGATIVE_INFINITY) continue
            var any = false
            for (j in i until minOf(n, i + maxLen)) {
                val hit = pieces[word.substring(starts[i], starts[j + 1])] ?: continue
                any = any || j == i
                val s = best[i] + hit.second
                if (s > best[j + 1]) { best[j + 1] = s; backFrom[j + 1] = i; backId[j + 1] = hit.first }
            }
            if (!any) {   // no piece starts with this character: unknown, then byte fallback
                val s = best[i] + unkScore
                if (s > best[i + 1]) { best[i + 1] = s; backFrom[i + 1] = i; backId[i + 1] = -1 }
            }
        }
        val out = ArrayList<Int>()
        var k = n
        while (k > 0) {
            val i = backFrom[k]
            if (backId[k] == -1) {
                val enc = word.substring(starts[i], starts[k]).toByteArray(Charsets.UTF_8)
                for (b in enc.reversed()) out.add(bytes[b.toInt() and 0xFF].let { if (it == -1) unkId else it })
            } else out.add(backId[k])
            k = i
        }
        out.reverse()
        return out
    }

    private fun segment(seg: String): List<Int> {
        if (seg.isEmpty()) return emptyList()
        val s = ("▁" + seg).replace(' ', '▁')
        val out = ArrayList<Int>()
        var start = 0
        for (i in 1..s.length) {
            if (i == s.length || s[i] == '▁') { out.addAll(viterbi(s.substring(start, i))); start = i }
        }
        return out
    }

    fun encode(text: String): IntArray {
        val ids = ArrayList<Int>()
        var rest = text
        while (rest.isNotEmpty()) {
            var pos = -1
            var tok: Pair<String, Int>? = null
            for (a in added) {
                val p = rest.indexOf(a.first)
                if (p != -1 && (pos == -1 || p < pos || (p == pos && a.first.length > tok!!.first.length))) { pos = p; tok = a }
            }
            if (pos == -1) { ids.addAll(segment(rest)); break }
            ids.addAll(segment(rest.substring(0, pos)))
            ids.add(tok!!.second)
            rest = rest.substring(pos + tok.first.length)
        }
        return ids.toIntArray()
    }
}
