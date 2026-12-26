package com.thesunnahrevival.sunnahassistant.views.settings

import com.thesunnahrevival.sunnahassistant.views.others.WebViewFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

class PrivacyPolicyFragment : WebViewFragment() {

    override fun getLink() = "file:///android_asset/policy.html"

    override fun createScreenBars(default: ScreenBars) = default
}
