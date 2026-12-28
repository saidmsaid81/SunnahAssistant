package com.thesunnahrevival.sunnahassistant.audio

/** Everything the user chooses before or while listening. */
data class ListeningSetup(
    val selection: ListeningSelection,
    val plan: ListeningPlan,
    val reciter: Reciter,
    /** Null when only the Quran is played. */
    val meaning: SpokenTranslation?,
    val repeats: RepeatOptions
) {
    /** What has to be on the phone to listen without internet. */
    val sources: List<AudioSource> get() = listOfNotNull(reciter, meaning)
}
