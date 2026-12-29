package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number

data class BreakdownRow(val label: String, val correct: Int, val wrong: Int) {
    val percent: Int get() = if (correct + wrong == 0) 0 else (correct * 100) / (correct + wrong)
}

data class StatsSummary(
    val totalAnswered: Int,
    val totalCorrect: Int,
    val totalWrong: Int,
    val successPercent: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val byCase: List<BreakdownRow>,
    val byGender: List<BreakdownRow>,
    val byArticleType: List<BreakdownRow>,
    val byNumber: List<BreakdownRow>,
    val recent: List<ExerciseStat>
)

class StatsCalculator {
    fun compute(answeredStats: List<ExerciseStat>, recent: List<ExerciseStat> = emptyList()): StatsSummary {
        // answeredStats newest-first (isDontKnow = false)
        val total = answeredStats.size
        val correct = answeredStats.count { it.isCorrect }
        val wrong = total - correct
        val percent = if (total == 0) 0 else (correct * 100) / total

        val chronological = answeredStats.reversed()
        var current = 0
        var best = 0
        var run = 0
        for (s in chronological) {
            if (s.isCorrect) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        current = run

        fun row(key: String, label: String, selector: (ExerciseStat) -> String): BreakdownRow {
            val item = answeredStats.filter { selector(it) == key }
            return BreakdownRow(label, item.count { it.isCorrect }, item.count { !it.isCorrect })
        }

        return StatsSummary(
            totalAnswered = total,
            totalCorrect = correct,
            totalWrong = wrong,
            successPercent = percent,
            currentStreak = current,
            bestStreak = best,
            byCase = Case.entries.map { c -> row(c.name, "${c.labelDe} (${c.labelRu.lowercase()})") { it.case.name } },
            byGender = Gender.entries.map { g -> row(g.name, g.labelRu) { it.gender.name } },
            byArticleType = ArticleType.entries.map { a -> row(a.name, a.labelRu) { it.articleType.name } },
            byNumber = Number.entries.map { n -> row(n.name, n.labelDe) { it.number.name } },
            recent = recent
        )
    }
}
