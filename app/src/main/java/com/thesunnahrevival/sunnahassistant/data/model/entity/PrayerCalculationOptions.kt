package com.thesunnahrevival.sunnahassistant.data.model.entity

/**
 * The position of each value is saved in the database and in backups, and it is the position in
 * the `calculation_methods` list. Only add values at the end, and never move or remove one.
 */
enum class CalculationMethod {
    MUSLIM_WORLD_LEAGUE,
    EGYPTIAN,
    KARACHI,
    UMM_AL_QURA,
    DUBAI,
    MOON_SIGHTING_COMMITTEE,
    NORTH_AMERICA,
    KUWAIT,
    QATAR,
    SINGAPORE
}

/** Saved by position like [CalculationMethod]; shown in the `asr_juristic_method` list. */
enum class Madhab {
    SHAFI,
    HANAFI
}
