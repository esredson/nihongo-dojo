package com.hiraganadojo

/**
 * Practice modes. Each has its own history and ranks. Flashcard progress belongs to
 * the script: BOTH reads and writes the Hiragana and Katakana progress.
 */
enum class Mode(
    val glyph: String,
    val jp: String,
    val title: String,
    /** Storage prefix. Hiragana keeps the original keys so old history survives. */
    val prefix: String,
    /** Rank thresholds are multiplied by this (phrases take longer to answer). */
    val rankFactor: Double,
) {
    HIRAGANA("あ", "ひらがな", "Hiragana", "", 1.0),
    KATAKANA("ア", "カタカナ", "Katakana", "kata_", 1.0),
    BOTH("あア", "かな", "Hiragana + Katakana", "both_", 1.0),
    CONVERSATION("話", "会話", "Conversation", "conv_", 0.25);

    val isKana get() = this != CONVERSATION
}

/** Which way conversation cards go. */
enum class Direction(val label: String) {
    MIXED("Both ways"),
    JP_TO_EN("日本語 → EN"),
    EN_TO_JP("EN → 日本語"),
}
