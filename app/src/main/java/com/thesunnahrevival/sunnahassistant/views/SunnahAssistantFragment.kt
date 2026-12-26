package com.thesunnahrevival.sunnahassistant.views

import android.os.Bundle
import android.view.View
import androidx.annotation.CallSuper
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.FloatingWindow
import androidx.navigation.fragment.findNavController
import com.google.firebase.analytics.FirebaseAnalytics
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars

open class SunnahAssistantFragment : Fragment() {
    val mainActivityViewModel by activityViewModels<SunnahAssistantViewModel>()
    private var screenBars = ScreenBars()

    @CallSuper
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val default = ScreenBars(
            screenKey = javaClass.name,
            title = currentScreenLabel()
        )
        showScreenBars(createScreenBars(default))
    }

    private fun currentScreenLabel(): String {
        val navController = findNavController()
        // A dialog destination (snooze) sits on top of a screen, which keeps its own title.
        val destination = navController.currentDestination.takeIf { it !is FloatingWindow }
            ?: navController.previousBackStackEntry?.destination
        return destination?.label?.toString().orEmpty()
    }

    /** Adds this screen's title, actions, menu, search or tab to [default]. */
    protected open fun createScreenBars(default: ScreenBars): ScreenBars = default

    /** For titles that are only known, or that change, while the screen is shown. */
    protected fun updateTitle(title: String) = showScreenBars(screenBars.copy(title = title))

    private fun showScreenBars(bars: ScreenBars) {
        screenBars = bars
        (activity as? MainActivity)?.showScreenBars(bars)
    }

    override fun onResume() {
        super.onResume()
        try {
            val bundle = Bundle()
            bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, this.javaClass.simpleName)
            bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, this.javaClass.simpleName)
            (requireActivity() as MainActivity).firebaseAnalytics.logEvent(
                FirebaseAnalytics.Event.SCREEN_VIEW,
                bundle
            )
        } catch (exception: IllegalArgumentException) {
            exception.printStackTrace()
        }

    }
}
