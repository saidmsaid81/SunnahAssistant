package com.thesunnahrevival.sunnahassistant.views.utilities

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.audio.Reciter
import com.thesunnahrevival.sunnahassistant.data.model.dto.QuranFeature

@Composable
internal fun getFeatureTitle(feature: QuranFeature): String = when (feature) {
    QuranFeature.LISTEN -> stringResource(R.string.new_listen_title)
    QuranFeature.RECITE -> stringResource(R.string.new_recite_title)
}

@Composable
internal fun getFeatureText(feature: QuranFeature): String = when (feature) {
    QuranFeature.LISTEN -> stringResource(R.string.new_listen_text, Reciter.entries.size)
    QuranFeature.RECITE -> stringResource(R.string.new_recite_text)
}
