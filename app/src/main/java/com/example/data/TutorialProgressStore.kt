package com.example.data

import android.content.Context

class TutorialProgressStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun completedStages(): Set<Int> {
        val raw = prefs.getStringSet(KEY_COMPLETED_STAGES, emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun markStageCompleted(stageIndex: Int) {
        val next = completedStages() + stageIndex
        prefs.edit()
            .putStringSet(KEY_COMPLETED_STAGES, next.map { it.toString() }.toSet())
            .apply()
    }

    fun nextRecommendedStage(totalStages: Int): Int {
        val done = completedStages()
        return (1..totalStages).firstOrNull { it !in done } ?: 1
    }

    private companion object {
        const val PREFS_NAME = "taverna_tutorial_progress"
        const val KEY_COMPLETED_STAGES = "completed_stages"
    }
}
