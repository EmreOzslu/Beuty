package com.beuty.app.ml

import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.Outcome

data class ConsistencyResult(val probes: Int, val agreements: Int) {
    val rate: Float? get() = if (probes == 0) null else agreements.toFloat() / probes
}

/** Tekrar sorulan çiftlerde ilk kararla aynı kişinin seçilme oranı. */
object Consistency {
    fun compute(history: List<ComparisonEntity>): ConsistencyResult {
        val firstWinner = HashMap<Pair<Long, Long>, Long>()
        var probes = 0
        var agreements = 0
        for (c in history.sortedBy { it.timestamp }) {
            val winner = when (c.outcome) {
                Outcome.FIRST -> c.firstId
                Outcome.SECOND -> c.secondId
                else -> continue
            }
            val key = minOf(c.firstId, c.secondId) to maxOf(c.firstId, c.secondId)
            if (c.isConsistencyProbe) {
                val previous = firstWinner[key] ?: continue
                probes++
                if (previous == winner) agreements++
            } else {
                firstWinner.putIfAbsent(key, winner)
            }
        }
        return ConsistencyResult(probes, agreements)
    }
}
