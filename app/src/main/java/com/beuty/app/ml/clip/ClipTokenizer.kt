package com.beuty.app.ml.clip

/**
 * CLIP BPE tokenizer'ı (openai/CLIP simple_tokenizer'ın Kotlin karşılığı).
 * ftfy/html temizliği yok; kavram prompt'ları sade İngilizce olduğu için gerekmiyor.
 */
class ClipTokenizer(
    private val encoder: Map<String, Int>,
    merges: List<String>,
) {
    private val bpeRanks: Map<Pair<String, String>, Int> = merges
        .filter { it.isNotBlank() && !it.startsWith("#version") }
        .mapIndexed { rank, line ->
            val (a, b) = line.split(" ")
            (a to b) to rank
        }
        .toMap()
    private val byteEncoder: Array<String> = bytesToUnicode()
    private val cache = HashMap<String, List<String>>()

    fun encode(text: String): LongArray {
        val cleaned = text.replace(Regex("\\s+"), " ").trim().lowercase()
        val ids = mutableListOf(START_TOKEN)
        for (match in PATTERN.findAll(cleaned)) {
            val token = match.value.toByteArray(Charsets.UTF_8)
                .joinToString("") { byteEncoder[it.toInt() and 0xFF] }
            bpe(token).forEach { piece -> ids += encoder[piece] ?: error("Bilinmeyen token: $piece") }
        }
        ids += END_TOKEN
        return ids.take(CONTEXT_LENGTH).map { it.toLong() }.toLongArray()
    }

    private fun bpe(token: String): List<String> = cache.getOrPut(token) {
        var word: List<String> = token.dropLast(1).map { it.toString() } + (token.last() + "</w>")
        while (word.size > 1) {
            val best = word.zipWithNext().minByOrNull { bpeRanks[it] ?: Int.MAX_VALUE } ?: break
            if (best !in bpeRanks) break
            val merged = ArrayList<String>(word.size)
            var i = 0
            while (i < word.size) {
                if (i < word.size - 1 && word[i] == best.first && word[i + 1] == best.second) {
                    merged += best.first + best.second
                    i += 2
                } else {
                    merged += word[i]
                    i += 1
                }
            }
            word = merged
        }
        word
    }

    companion object {
        const val START_TOKEN = 49406
        const val END_TOKEN = 49407
        const val CONTEXT_LENGTH = 77

        private val PATTERN = Regex(
            "<\\|startoftext\\|>|<\\|endoftext\\|>|'s|'t|'re|'ve|'m|'ll|'d|[\\p{L}]+|[\\p{N}]|[^\\s\\p{L}\\p{N}]+",
            RegexOption.IGNORE_CASE,
        )

        /** GPT-2/CLIP bytes_to_unicode tablosu. */
        private fun bytesToUnicode(): Array<String> {
            val printable = (('!'.code..'~'.code) + ('¡'.code..'¬'.code) + ('®'.code..'ÿ'.code)).toSet()
            var next = 0
            return Array(256) { b ->
                if (b in printable) b.toChar().toString() else (256 + next++).toChar().toString()
            }
        }
    }
}
