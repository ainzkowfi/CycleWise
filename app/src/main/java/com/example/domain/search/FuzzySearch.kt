package com.example.domain.search

/**
 * Small dependency-free fuzzy matcher used by the Cycle Wiki search.
 *
 * Handles, in order of confidence:
 *  - exact substrings ("estro" in "Estrogen"),
 *  - token prefixes ("endomet" in "Endometriosis"),
 *  - bounded typos per token ("endometrosis" -> "Endometriosis"),
 *  - in-order subsequences as a last resort ("pcos" in "polycystic ovary syndrome").
 *
 * All matching is local and deterministic: no network, no ML.
 */
object FuzzySearch {

    /**
     * Returns a confidence score when [query] loosely matches [candidate],
     * or null when it does not. Higher scores are stronger matches.
     */
    fun score(query: String, candidate: String): Int? {
        val q = normalize(query)
        val c = normalize(candidate)
        if (q.isBlank() || c.isBlank()) return null

        // Exact substring is the strongest signal.
        val index = c.indexOf(q)
        if (index >= 0) return 1000 - index.coerceAtMost(200)

        val queryTokens = tokenize(q)
        val candidateTokens = tokenize(c)
        if (queryTokens.isEmpty() || candidateTokens.isEmpty()) return null

        var total = 0
        for (queryToken in queryTokens) {
            var best: Int? = null
            for (candidateToken in candidateTokens) {
                val tokenScore = tokenScore(queryToken, candidateToken)
                if (tokenScore != null && (best == null || tokenScore > best)) {
                    best = tokenScore
                }
            }
            if (best == null) {
                // Last resort: every query character in order somewhere in the candidate.
                return if (isSubsequence(q.filter { it.isLetterOrDigit() }, c.filter { it.isLetterOrDigit() })) {
                    200
                } else {
                    null
                }
            }
            total += best
        }
        return total
    }

    fun matches(query: String, candidate: String): Boolean = score(query, candidate) != null

    private fun tokenScore(query: String, token: String): Int? {
        if (token == query) return 100
        if (token.startsWith(query)) return 90 - (token.length - query.length).coerceAtMost(20)
        if (query.length >= 3 && query.startsWith(token)) return 70

        val maxDistance = when {
            query.length <= 3 -> 0
            query.length <= 5 -> 1
            query.length <= 8 -> 2
            else -> 3
        }
        if (maxDistance == 0) return null
        val distance = levenshtein(query, token)
        return if (distance <= maxDistance) 60 - distance * 10 else null
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(
                    current[j - 1] + 1,
                    previous[j] + 1,
                    previous[j - 1] + cost
                )
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    private fun isSubsequence(query: String, candidate: String): Boolean {
        if (query.isEmpty()) return false
        var index = 0
        for (char in candidate) {
            if (char == query[index]) {
                index++
                if (index == query.length) return true
            }
        }
        return false
    }

    private fun normalize(text: String): String = text.lowercase().trim()

    private fun tokenize(text: String): List<String> =
        text.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
}
