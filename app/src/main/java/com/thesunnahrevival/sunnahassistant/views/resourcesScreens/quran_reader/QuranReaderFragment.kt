package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.viewModels
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.Line
import com.thesunnahrevival.sunnahassistant.databinding.FragmentQuranReaderBinding
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.getLocale
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranReaderViewModel
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.adapters.QuranPageAdapter
import com.thesunnahrevival.sunnahassistant.views.customviews.HighlightOverlayView
import com.thesunnahrevival.sunnahassistant.views.listeners.QuranPageInteractionListener
import com.thesunnahrevival.sunnahassistant.views.reduceDragSensitivity
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.MARK_AS_COMPLETE_RESULT_KEY
import com.thesunnahrevival.sunnahassistant.views.resourcesScreens.ResourcesNextActionFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

class QuranReaderFragment : SunnahAssistantFragment(), QuranPageInteractionListener {
    private var _quranReaderBinding: FragmentQuranReaderBinding? = null
    private val quranReaderBinding get() = _quranReaderBinding

    private var stayInImmersiveMode = false
    private var isImmersive = false

    private var lastTouchX: Float = 0f
    private var lastTouchY: Float = 0f

    private var isAyahTranslationShowing = false
    private var isQuranDataReady = false
    private var isViewPagerInitialized = false

    private val viewmodel by viewModels<QuranReaderViewModel>()

    private var tapTutorialSnackbar: Snackbar? = null
    private var longPressTutorialSnackbar: Snackbar? = null

    private lateinit var quranPageAdapter: QuranPageAdapter


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        super.onCreateView(inflater, container, savedInstanceState)

        setCurrentPageFromArgumentIfAvailable()

        _quranReaderBinding = FragmentQuranReaderBinding.inflate(inflater)
        setupDock()

        quranPageAdapter = QuranPageAdapter(
            activity = requireActivity(),
            pageNumbers = (1..604).toList(),
            listener = this
        )
        observeQuranDataPrepopulation()
        observeActiveQuranPageProfile()
        handleBackPressed()

        mainActivityViewModel.navBarHeight.observe(viewLifecycleOwner) { applyBottomInset() }


        requireActivity().supportFragmentManager.setFragmentResultListener(
            MARK_AS_COMPLETE_RESULT_KEY,
            viewLifecycleOwner
        ) { _, _ ->
            val currentPage = mainActivityViewModel.getCurrentQuranPage()
            updateDock(currentPage)
            val pageView = quranReaderBinding?.viewPager?.findViewWithTag<View>(currentPage) ?: return@setFragmentResultListener
            showNextActionIfAvailable(pageView, currentPage)
        }

        return quranReaderBinding?.root
    }

    override fun onResume() {
        super.onResume()
        if (isQuranDataReady) {
            val currentPage = mainActivityViewModel.getCurrentQuranPage()
            quranReaderBinding?.viewPager?.setCurrentItem((currentPage - 1), false)
        }
    }

    private val pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            super.onPageSelected(position)
            viewmodel.getLinesByPageNumber(position + 1)
            mainActivityViewModel.updateCurrentPage(position + 1)
            val highlightOverlay: HighlightOverlayView? = quranReaderBinding?.viewPager
                ?.findViewWithTag("overlay_$position")
            highlightOverlay?.clearHighlights()
            updateDock(position + 1)
        }
    }

    override fun onQuranPageClick(view: View) {
        if (stayInImmersiveMode) {
            view.performLongClick()
            return
        }

        val hadTapTutorialSnackbar = tapTutorialSnackbar != null
        tapTutorialSnackbar?.dismiss()
        tapTutorialSnackbar = null
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.setHasSeenTapTutorial()
            if (hadTapTutorialSnackbar) {
                quranReaderBinding?.root?.let { rootView ->
                    showLongPressTutorialIfNeeded(rootView)
                }
            }
        }

        if (isImmersive) {
            leaveImmersiveMode()
        } else {
            enterImmersiveMode()
        }
    }

    override fun isInImmersiveMode(): Boolean = isImmersive
    override fun onQuranPageLongClick(
        view: View,
        highlightOverlay: HighlightOverlayView
    ) {
        longPressTutorialSnackbar?.dismiss()
        longPressTutorialSnackbar = null
        viewLifecycleOwner.lifecycleScope.launch {
            viewmodel.setHasSeenLongPressTutorial()
        }
        view.parent.requestDisallowInterceptTouchEvent(true)

        if (!stayInImmersiveMode) {
            enterImmersiveMode()
            stayInImmersiveMode = true
        }

        val location = IntArray(2)
        view.getLocationOnScreen(location)

        val rawX = lastTouchX - location[0]
        val rawY = lastTouchY - location[1]

        val x = (rawX - highlightOverlay.getOffsetX()) / highlightOverlay.getScaleX()
        val y = (rawY - highlightOverlay.getOffsetY()) / highlightOverlay.getScaleY()

        val lines = viewmodel.lines
        val selectedLine = getSelectedLine(lines, x, y)

        selectedLine?.let { mainActivityViewModel.setSelectedAyahId(it.ayahId) }
    }

    override fun setLastTouchCoordinates(x: Float, y: Float) {
        lastTouchX = x
        lastTouchY = y
    }

    override fun onPageNotFound(
        pageNumber: Int
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            if (!viewmodel.hasSeenDownloadFilesDialog &&
                !viewmodel.isHideDownloadFilePrompt() &&
                !viewmodel.isTallUpgradeAvailable()) {
                viewmodel.hasSeenDownloadFilesDialog = true
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    val fm = requireActivity().supportFragmentManager
                    if (fm.findFragmentByTag("tall_quran_upgrade") == null &&
                        fm.findFragmentByTag("download_files") == null) {
                        val fragment = DownloadFileBottomSheetFragment.newInstance()
                        fragment.show(fm, "download_files")
                    }
                }
            }

            var downloadedProfile: com.thesunnahrevival.sunnahassistant.utilities.QuranPageProfile? = null
            try {
                downloadedProfile = viewmodel.downloadQuranPage(pageNumber)
            } catch(e: Exception) {
                e.printStackTrace()
            }
            withContext(Dispatchers.Main) {
                if (downloadedProfile != null && quranPageAdapter.pageProfile != downloadedProfile) {
                    quranPageAdapter.pageProfile = downloadedProfile
                    val currentPage = (quranReaderBinding?.viewPager?.currentItem ?: 0) + 1
                    viewmodel.getLinesByPageNumber(currentPage)
                    quranReaderBinding?.viewPager?.adapter?.notifyDataSetChanged()
                } else {
                    quranReaderBinding?.viewPager?.adapter?.notifyItemChanged((pageNumber - 1))
                }
            }
        }
    }

    override fun onDownloadAllPagesRequested() {
        val fragment = DownloadFileBottomSheetFragment()
        
        val args = Bundle().apply {
            putBoolean("auto_start_download", true)
        }
        fragment.arguments = args
        
        if (!fragment.isVisible) {
            fragment.show(
                requireActivity().supportFragmentManager,
                "download_files_from_timeout"
            )
        }
    }

    override fun onPageLoaded(pageNumber: Int) {
        if ((pageNumber - 1) == quranReaderBinding?.viewPager?.currentItem) {
            mainActivityViewModel.refreshSelectedAyahId()
        }
    }

    override fun updatePageHeader(view: View, pageNumber: Int) {
        val surahNameLabel = view.findViewById<TextView?>(R.id.surah_name_label) ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val surah = withContext(Dispatchers.IO) {
                viewmodel.getSurahByPage(pageNumber)
            }

            if (!isAdded || view.tag != pageNumber) {
                return@launch
            }

            val locale = context?.getLocale() ?: return@launch
            surahNameLabel.text = if (locale.language.equals("ar", ignoreCase = true)) {
                surah?.arabicName
            } else {
                surah?.transliteratedName
            }
        }
    }

    override fun showNextActionIfAvailable(view: View, pageNumber: Int) {
        val nextActionView = view.findViewById<MaterialButton>(R.id.next_action)
        val pageNumberView = view.findViewById<TextView>(R.id.page_number)

        viewLifecycleOwner.lifecycleScope.launch {
            val nextAction = withContext(Dispatchers.IO) {
                viewmodel.getNextAction(pageNumber)
            }

            if (!isAdded || view.tag != pageNumber) {
                return@launch
            }

            if (nextAction != null) {
                val context = context ?: return@launch
                val text = "${context.getString(R.string.next)}: ${context.getString(nextAction.actionResId)}"
                
                if (view.tag != pageNumber) {
                    return@launch
                }
                
                nextActionView.visibility = View.VISIBLE
                nextActionView.text = text
                (pageNumberView.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                    lp.gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    pageNumberView.layoutParams = lp
                }
                nextActionView.setOnClickListener {
                    if (isAdded) {
                        val fragment = ResourcesNextActionFragment()
                        fragment.show(
                            requireActivity().supportFragmentManager,
                            "resources_next_action"
                        )
                    }
                }
            } else {
                nextActionView.visibility = View.GONE
                (pageNumberView.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                    lp.gravity = Gravity.CENTER
                    pageNumberView.layoutParams = lp
                }
                nextActionView.setOnClickListener { }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tapTutorialSnackbar?.dismiss()
        longPressTutorialSnackbar?.dismiss()
        tapTutorialSnackbar = null
        longPressTutorialSnackbar = null
        mainActivityViewModel.setSelectedAyahId(null)
        if (isViewPagerInitialized) {
            quranReaderBinding?.viewPager?.unregisterOnPageChangeCallback(pageChangeCallback)
        }
        (activity as? MainActivity)?.supportActionBar?.show()
        _quranReaderBinding = null
        viewmodel.hasSeenDownloadFilesDialog = false
        isQuranDataReady = false
        isViewPagerInitialized = false
        leaveImmersiveMode()
    }

    override fun handleEdgeToEdge() {
        // The dock replaces the toolbar in the reader.
        (activity as? MainActivity)?.supportActionBar?.hide()
        applyBottomInset()
    }

    // Uses the nav bar size even while it is hidden, so immersive mode never moves the page.
    private fun applyBottomInset() {
        val root = quranReaderBinding?.root ?: return
        val decorView = activity?.window?.decorView ?: return
        val bottom = ViewCompat.getRootWindowInsets(decorView)
            ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
            ?.bottom
            ?.takeIf { it > 0 }
            ?: mainActivityViewModel.navBarHeight.value
            ?: 0
        // Padding, not margin: the root has clipToPadding="false" so the dock's shadow can fall into the nav bar area.
        if (root.paddingBottom != bottom) root.updatePadding(bottom = bottom)
    }

    private fun setupDock() {
        val binding = quranReaderBinding ?: return
        binding.dockBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
        binding.dockTranslations.setOnClickListener {
            if (isQuranDataReady) findNavController().navigate(R.id.pageTranslationFragment)
        }
        binding.dockBookmark.setOnClickListener {
            if (isQuranDataReady) toggleCurrentPageBookmark()
        }
        binding.dockSurahs.setOnClickListener { openSurahList() }
        binding.dockPageTotal.text = getString(R.string.quran_page_of_total, "604")
        updateDock(mainActivityViewModel.getCurrentQuranPage())
    }

    // Opens on top of the reader so back returns to the page; if the reader was opened from the list, go back to it.
    private fun openSurahList() {
        val navController = findNavController()
        if (!navController.popBackStack(R.id.surahList, false)) {
            navController.navigate(R.id.surahList)
        }
    }

    private fun updateDock(pageNumber: Int) {
        val binding = quranReaderBinding ?: return
        binding.dockPageNumber.text = pageNumber.toString()
        updateBookmarkIconForCurrentPage()

        viewLifecycleOwner.lifecycleScope.launch {
            val nextAction = withContext(Dispatchers.IO) { viewmodel.getNextAction(pageNumber) }
            val currentBinding = quranReaderBinding ?: return@launch
            if (!isAdded || currentPageNumber() != pageNumber) return@launch

            if (nextAction != null) {
                currentBinding.dockNextAction.text =
                    "${getString(R.string.next)}: ${getString(nextAction.actionResId)}"
                currentBinding.dockNextAction.setOnClickListener {
                    if (isAdded) {
                        ResourcesNextActionFragment().show(
                            requireActivity().supportFragmentManager,
                            "resources_next_action"
                        )
                    }
                }
                currentBinding.dockNextAction.visibility = View.VISIBLE
                currentBinding.dockPageInfo.visibility = View.GONE
            } else {
                currentBinding.dockNextAction.visibility = View.GONE
                currentBinding.dockNextAction.setOnClickListener(null)
                currentBinding.dockPageInfo.visibility = View.VISIBLE
            }
        }
    }

    private fun currentPageNumber(): Int = mainActivityViewModel.getCurrentQuranPage()

    private fun setDockVisible(visible: Boolean) {
        val dock = quranReaderBinding?.quranDock ?: return
        dock.animate().cancel()
        if (visible) {
            dock.visibility = View.VISIBLE
            dock.animate().alpha(1f).setDuration(DOCK_FADE_MS).start()
        } else {
            dock.animate().alpha(0f).setDuration(DOCK_FADE_MS)
                .withEndAction { dock.visibility = View.INVISIBLE }
                .start()
        }
    }

    private fun handleBackPressed() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (stayInImmersiveMode) {
                    leaveImmersiveMode()
                    stayInImmersiveMode = false
                } else {
                    isEnabled = false
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun enterImmersiveMode() {
        val activity = activity as MainActivity
        isImmersive = true
        setDockVisible(false)
        setPageFootersVisibility(View.VISIBLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = activity.window.insetsController
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars())
                controller.hide(WindowInsets.Type.navigationBars())
            }
        } else {
            activity.window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
        }
    }

    private fun leaveImmersiveMode() {
        val activity = activity as MainActivity
        isImmersive = false
        setDockVisible(true)
        setPageFootersVisibility(View.INVISIBLE)

        getHighlightOverlay()?.clearHighlights()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = activity.window.insetsController
            if (controller != null) {
                controller.show(WindowInsets.Type.statusBars())
                controller.show(WindowInsets.Type.navigationBars())
            }
        } else {
            activity.window.decorView.postDelayed({
                var flags = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)


                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                }

                activity.window.decorView.systemUiVisibility = flags
            }, 100)
        }
    }

    private fun setPageFootersVisibility(visibility: Int) {
        val recyclerView = quranReaderBinding?.viewPager?.getChildAt(0) as? ViewGroup ?: return
        for (i in 0 until recyclerView.childCount) {
            recyclerView.getChildAt(i).findViewById<View>(R.id.page_footer)?.visibility = visibility
        }
    }

    private fun getHighlightOverlay(): HighlightOverlayView? {
        val pageNumber = quranPageAdapter.pageNumbers[quranReaderBinding?.viewPager?.currentItem ?: 0]
        return quranReaderBinding?.viewPager
            ?.findViewWithTag("overlay_$pageNumber")
    }

    private fun handleAyahSelection() {
        mainActivityViewModel.selectedAyahId.observe(viewLifecycleOwner) { ayahId ->
            if (ayahId == null) {
                return@observe
            }
            lifecycleScope.launch(Dispatchers.IO) {
                val linesToHighlight = viewmodel.getLinesByAyahId(ayahId)

                if (linesToHighlight.isEmpty()) {
                    return@launch
                }

                val pageNumber = linesToHighlight.first().pageNumber

                withContext(Dispatchers.Main) {
                    if (quranReaderBinding?.viewPager?.currentItem == pageNumber - 1) {
                        highlightAyah(linesToHighlight)
                    } else {
                        val callback = object : ViewPager2.OnPageChangeCallback() {
                            override fun onPageScrollStateChanged(state: Int) {
                                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                                    quranReaderBinding?.viewPager?.unregisterOnPageChangeCallback(this)
                                    view?.post {
                                        highlightAyah(linesToHighlight)
                                    }
                                }
                            }
                        }
                        quranReaderBinding?.viewPager?.registerOnPageChangeCallback(callback)
                        quranReaderBinding?.viewPager?.setCurrentItem(pageNumber - 1, true)
                    }
                }
            }
        }
    }

    private fun highlightAyah(linesToHighlight: List<Line>) {
        val coordinates = linesToHighlight.map {
            HighlightOverlayView.Coordinates(it.minX, it.minY, it.maxX, it.maxY)
        }.toList()

        if (coordinates.isNotEmpty()) {
            val highlightOverlay = getHighlightOverlay()
            highlightOverlay?.clearHighlights()
            highlightOverlay?.setHighlightCoordinates(coordinates)

            if (!isAyahTranslationShowing &&
                requireActivity().supportFragmentManager.findFragmentByTag("ayah_translation") == null) {
                
                isAyahTranslationShowing = true
                val fragment = AyahTranslationFragment()
                
                fragment.lifecycle.addObserver(object : DefaultLifecycleObserver {
                    override fun onDestroy(owner: LifecycleOwner) {
                        isAyahTranslationShowing = false
                        fragment.lifecycle.removeObserver(this)
                    }
                })
                
                fragment.show(
                    requireActivity().supportFragmentManager,
                    "ayah_translation"
                )
            }
        }
    }

    private fun toggleCurrentPageBookmark() {
        val currentPageNumber = (quranReaderBinding?.viewPager?.currentItem ?: 0) + 1
        lifecycleScope.launch {
            viewmodel.togglePageBookmark(currentPageNumber)
            updateBookmarkIconForCurrentPage()
        }
    }

    private fun updateBookmarkIconForCurrentPage() {
        val pageNumber = currentPageNumber()
        viewLifecycleOwner.lifecycleScope.launch {
            val isBookmarked = viewmodel.isPageBookmarked(pageNumber)
            val bookmarkButton = quranReaderBinding?.dockBookmark ?: return@launch
            if (currentPageNumber() != pageNumber) return@launch
            bookmarkButton.setImageResource(
                if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
            )
        }
    }

    private fun setCurrentPageFromArgumentIfAvailable() {
        val page = arguments?.getInt(QURAN_PAGE_FROM_NOTIFICATION, -1) ?: -1

        if (page != -1) {
            mainActivityViewModel.updateCurrentPage(page, false)
            val notificationId = arguments?.getInt(NOTIFICATION_ID, -1) ?: -1
            if (notificationId != -1) {
                val notificationManager =
                    requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(notificationId)
            }
        }
    }

    private fun showTutorial() {
        viewLifecycleOwner.lifecycleScope.launch {
            if (!isQuranDataReady || tapTutorialSnackbar != null || longPressTutorialSnackbar != null) {
                return@launch
            }

            val hasSeenTapTutorial = viewmodel.hasSeenTapTutorial()
            val hasSeenLongPressTutorial = viewmodel.hasSeenLongPressTutorial()

            quranReaderBinding?.root?.let { view ->
                if (!hasSeenTapTutorial) {
                    tapTutorialSnackbar = showTutorialSnackbar(
                        view,
                        getString(R.string.tap_the_page_to_enter_leave_full_screen_mode)
                    ) {
                        if (tapTutorialSnackbar == null) return@showTutorialSnackbar
                        tapTutorialSnackbar = null
                        viewLifecycleOwner.lifecycleScope.launch {
                            viewmodel.recordTapTutorialGotIt()
                            showLongPressTutorialIfNeeded(view)
                        }
                    }
                } else if (!hasSeenLongPressTutorial) {
                    showLongPressTutorialIfNeeded(view)
                }
            }
        }
    }

    private suspend fun showLongPressTutorialIfNeeded(view: FrameLayout) {
        if (!isAdded || longPressTutorialSnackbar != null) return
        if (!viewmodel.hasSeenLongPressTutorial()) {
            longPressTutorialSnackbar = showTutorialSnackbar(
                view,
                getString(R.string.hold_long_tap_ayah_to_view_its_translation)
            ) {
                if (longPressTutorialSnackbar == null) return@showTutorialSnackbar
                longPressTutorialSnackbar = null
                viewLifecycleOwner.lifecycleScope.launch {
                    viewmodel.recordLongPressTutorialGotIt()
                }
            }
        }
    }

    private fun showTutorialSnackbar(layout: FrameLayout, string: String, onAcknowledge: (View) -> Unit): Snackbar = Snackbar.make(
        requireContext(),
        layout,
        string,
        Snackbar.LENGTH_INDEFINITE
    ).apply {
        view.setBackgroundColor(ContextCompat.getColor(requireActivity(), R.color.fabColor))
        setAction(getString(R.string.got_it), onAcknowledge)
        setActionTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
        quranReaderBinding?.quranDock?.takeIf { it.visibility == View.VISIBLE }?.let { anchorView = it }
        show()
    }

    private fun getSelectedLine(
        lines: List<Line>,
        x: Float,
        y: Float
    ): Line? {
        val tolerance = 15f

        val selectedLine = lines.minByOrNull { line ->
            val distanceX = when {
                x < line.minX -> line.minX - x
                x > line.maxX -> x - line.maxX
                else -> 0f
            }

            val distanceY = when {
                y < line.minY -> line.minY - y
                y > line.maxY -> y - line.maxY
                else -> 0f
            }

            val totalDistance = sqrt(distanceX * distanceX + distanceY * distanceY)

            if (totalDistance <= tolerance) totalDistance else Float.MAX_VALUE
        }?.takeIf { line ->
            val distanceX = when {
                x < line.minX -> line.minX - x
                x > line.maxX -> x - line.maxX
                else -> 0f
            }
            val distanceY = when {
                y < line.minY -> line.minY - y
                y > line.maxY -> y - line.maxY
                else -> 0f
            }
            sqrt(distanceX * distanceX + distanceY * distanceY) <= tolerance
        }
        return selectedLine
    }

    private fun observeQuranDataPrepopulation() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.isQuranDataPrepopulatedFlow().collect { isReady ->
                    isQuranDataReady = isReady
                    updateQuranDataLoadingUi(isReady)
                    if (isReady) {
                        setupViewPagerIfNeeded()
                    }
                }
            }
        }
    }

    private fun observeActiveQuranPageProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.getActiveQuranPageProfileFlow().collect { profile ->
                    if (isViewPagerInitialized && quranPageAdapter.pageProfile != profile) {
                        quranPageAdapter.pageProfile = profile
                        val currentPage = (quranReaderBinding?.viewPager?.currentItem ?: 0) + 1
                        viewmodel.getLinesByPageNumber(currentPage)
                        quranPageAdapter.notifyDataSetChanged()
                    }
                }
            }
        }
    }

    private fun maybeShowTallUpgradePrompt() {
        if (mainActivityViewModel.isDeviceOffline ||
            mainActivityViewModel.hasShownTallQuranUpgradePromptThisSession) {
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val shouldPrompt = withContext(Dispatchers.IO) {
                viewmodel.isTallUpgradeAvailable() && !viewmodel.isHideTallUpgradePrompt()
            }
            if (!isAdded || !shouldPrompt) return@launch
            val fm = requireActivity().supportFragmentManager
            if (fm.findFragmentByTag("tall_quran_upgrade") == null) {
                mainActivityViewModel.hasShownTallQuranUpgradePromptThisSession = true
                DownloadFileBottomSheetFragment.newInstance(isTallUpgrade = true)
                    .show(fm, "tall_quran_upgrade")
            }
        }
    }

    private fun setupViewPagerIfNeeded() {
        if (isViewPagerInitialized) {
            val currentPage = mainActivityViewModel.getCurrentQuranPage()
            quranReaderBinding?.viewPager?.setCurrentItem(currentPage - 1, false)
            return
        }

        val viewPager = quranReaderBinding?.viewPager ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            quranPageAdapter.pageProfile = withContext(Dispatchers.IO) {
                viewmodel.getActiveQuranPageProfile()
            }
            if (!isAdded || isViewPagerInitialized) return@launch

            viewPager.offscreenPageLimit = 2
            viewPager.adapter = quranPageAdapter
            viewPager.reduceDragSensitivity(4)
            viewPager.registerOnPageChangeCallback(pageChangeCallback)
            handleAyahSelection()

            isViewPagerInitialized = true
            val currentPage = mainActivityViewModel.getCurrentQuranPage()
            viewPager.setCurrentItem(currentPage - 1, false)
            showTutorial()
            maybeShowTallUpgradePrompt()
        }
    }

    private fun updateQuranDataLoadingUi(isReady: Boolean) {
        quranReaderBinding?.quranDataLoadingContainer?.visibility = if (isReady) {
            View.GONE
        } else {
            View.VISIBLE
        }

        quranReaderBinding?.viewPager?.visibility = if (isReady) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    companion object {
        private const val DOCK_FADE_MS = 150L
    }
}
