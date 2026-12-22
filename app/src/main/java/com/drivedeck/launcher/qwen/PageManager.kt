package com.drivedeck.launcher.qwen

import android.view.View
import android.widget.LinearLayout

class PageManager(private val container: LinearLayout) {
    private var currentPage: Int = 0
    private val pages = mutableListOf<View>()
    private var onPageChanged: ((Int) -> Unit)? = null

    fun addPage(view: View) {
        pages.add(view)
        if (pages.size == 1) {
            container.addView(view)
        }
    }

    fun showPage(index: Int) {
        if (index < 0 || index >= pages.size || index == currentPage) return
        container.removeAllViews()
        container.addView(pages[index])
        currentPage = index
        onPageChanged?.invoke(index)
    }

    fun getCurrentPage(): Int = currentPage
    fun setPageChangeListener(listener: (Int) -> Unit) { onPageChanged = listener }
}
