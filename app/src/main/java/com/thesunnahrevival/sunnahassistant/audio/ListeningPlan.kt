package com.thesunnahrevival.sunnahassistant.audio

/** What the user picked to listen to. */
sealed interface ListeningSelection {

    /** Played in the order of the Mushaf. */
    data class Surahs(val surahIds: Set<Int>) : ListeningSelection

    data class Pages(val first: Int, val last: Int) : ListeningSelection

    data class Ayahs(val surahId: Int, val first: Int, val last: Int) : ListeningSelection
}

/** The ids of the ayahs to play. The [ranges] are in order and do not overlap. */
data class ListeningPlan(val ranges: List<IntRange>) {

    val first: Int get() = ranges.first().first

    val last: Int get() = ranges.last().last

    val ayahCount: Int get() = ranges.sumOf { it.count() }

    operator fun contains(ayahId: Int) = ranges.any { ayahId in it }

    /** How many ayahs come before [ayahId]. */
    fun countBefore(ayahId: Int): Int =
        ranges.sumOf { range -> (minOf(ayahId, range.last + 1) - range.first).coerceAtLeast(0) }

    fun ayahAfter(ayahId: Int): Int? =
        if (ayahId + 1 in this) ayahId + 1 else ranges.find { it.first > ayahId }?.first

    fun ayahBefore(ayahId: Int): Int? =
        if (ayahId - 1 in this) ayahId - 1 else ranges.findLast { it.last < ayahId }?.last
}

/** How often each ayah and the whole selection are played. */
data class RepeatOptions(val ayahTimes: Int = 1, val selectionTimes: Int = 1) {
    companion object {
        const val FOREVER = Int.MAX_VALUE
    }
}

/** One recording. The basmalah before a surah belongs to the first ayah of that surah. */
data class AudioTrack(
    val ayahId: Int,
    val part: Part = Part.RECITATION,
    /** Counts from 0, like [round]. */
    val repetition: Int = 0,
    val round: Int = 0
) {
    enum class Part { BASMALAH, RECITATION, MEANING }

    val isBasmalah: Boolean get() = part == Part.BASMALAH

    val isMeaning: Boolean get() = part == Part.MEANING
}

/** Which recording follows which. The meaning comes after every repetition of the ayah. */
class TrackSequence(
    private val plan: ListeningPlan,
    private val repeats: RepeatOptions,
    private val hasMeaning: Boolean,
    private val opensWithBasmalah: (ayahId: Int) -> Boolean
) {
    fun startOf(ayahId: Int, round: Int = 0) = AudioTrack(
        ayahId = ayahId,
        // Not when a single ayah is repeated.
        part = if (plan.ayahCount > 1 && opensWithBasmalah(ayahId)) {
            AudioTrack.Part.BASMALAH
        } else {
            AudioTrack.Part.RECITATION
        },
        round = round
    )

    /** Null after the last one. */
    fun after(track: AudioTrack): AudioTrack? = when {
        track.isBasmalah -> skipFrom(track)
        hasMeaning && !track.isMeaning -> track.copy(part = AudioTrack.Part.MEANING)
        track.repetition + 1 < repeats.ayahTimes ->
            track.copy(part = AudioTrack.Part.RECITATION, repetition = track.repetition + 1)
        else -> skipFrom(track)
    }

    /** Like [after], without the repetitions and the meaning that are left. */
    fun skipFrom(track: AudioTrack): AudioTrack? {
        if (track.isBasmalah) return track.copy(part = AudioTrack.Part.RECITATION)
        plan.ayahAfter(track.ayahId)?.let { return startOf(it, track.round) }
        return if (track.round + 1 < repeats.selectionTimes) startOf(plan.first, track.round + 1) else null
    }
}
