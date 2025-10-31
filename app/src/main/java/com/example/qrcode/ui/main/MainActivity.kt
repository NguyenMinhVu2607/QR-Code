package com.example.qrcode.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView

import androidx.lifecycle.Lifecycle
import com.example.qrcode.base.BaseActivity
import com.example.qrcode.databinding.ActivityMainBinding
import com.example.qrcode.ui.fragment.GenerateFragment
import com.example.qrcode.ui.fragment.HistoryFragment
import androidx.core.content.ContextCompat
import com.example.qrcode.R
import com.example.qrcode.ui.fragment.ScanFragment


class MainActivity : BaseActivity<ActivityMainBinding>() {

    override fun createBinding(inflater: LayoutInflater) =
        ActivityMainBinding.inflate(inflater)


    private val TAG_SCAN = "tab_scan"
    private val TAG_GENERATE = "tab_generate"
    private val TAG_HISTORY = "tab_history"
    private val KEY_SELECTED_TAB = "selected_tab"

    private enum class Tab { SCAN, GENERATE, HISTORY }

    private var currentTab: Tab = Tab.SCAN

    private val fm get() = supportFragmentManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Khôi phục tab
        currentTab = savedInstanceState?.getString(KEY_SELECTED_TAB)?.let {
            runCatching { Tab.valueOf(it) }.getOrDefault(Tab.SCAN)
        } ?: Tab.SCAN

        // Khởi tạo (add một lần) 2 fragment UI (Generate/History)
        ensureFragments()

        // Chọn tab hiện tại
        switchTo(currentTab, firstTime = true)

        // Click bottom bar:
        binding.tvGenerate.setOnClickListener { switchTo(Tab.GENERATE) }
        binding.tvHistory.setOnClickListener { switchTo(Tab.HISTORY) }
        binding.btnQrScan.setOnClickListener { switchTo(Tab.SCAN) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_SELECTED_TAB, currentTab.name)
        super.onSaveInstanceState(outState)
    }

    /** Add fragment đúng chuẩn chỉ 1 lần, tránh recreate trên rotate */
    private fun ensureFragments() {
        // Tìm nếu đã tồn tại (sau recreate)
        var gen = fm.findFragmentByTag(TAG_GENERATE)
        var his = fm.findFragmentByTag(TAG_HISTORY)

        fm.beginTransaction().apply {
            setReorderingAllowed(true)

            if (gen == null) {
                gen = GenerateFragment()
                add(binding.fragmentContainer.id, gen, TAG_GENERATE)
                hide(gen)
                setMaxLifecycle(gen, Lifecycle.State.STARTED)
            }

            if (his == null) {
                his = HistoryFragment()
                add(binding.fragmentContainer.id, his, TAG_HISTORY)
                hide(his)
                setMaxLifecycle(his, Lifecycle.State.STARTED)
            }
        }.commit()
    }

    private fun switchTo(target: Tab, firstTime: Boolean = false) {
        if (target == currentTab && !firstTime) return
        currentTab = target

        val gen = fm.findFragmentByTag(TAG_GENERATE)
        val his = fm.findFragmentByTag(TAG_HISTORY)
        val scan = fm.findFragmentByTag(TAG_SCAN) ?: run {
            // add ScanFragment 1 lần
            val f = ScanFragment()
            fm.beginTransaction()
                .add(binding.fragmentContainer.id, f, TAG_SCAN)
                .hide(f)
                .setMaxLifecycle(f, Lifecycle.State.STARTED)
                .commitNowAllowingStateLoss()
            f
        }

        fm.beginTransaction().apply {
            setReorderingAllowed(true)
            // luôn hiện container vì Scan cũng ở trong container
            binding.fragmentContainer.visibility = View.VISIBLE

            when (target) {
                Tab.SCAN -> {
                    show(scan); setMaxLifecycle(scan, Lifecycle.State.RESUMED)
                    gen?.let { hide(it); setMaxLifecycle(it, Lifecycle.State.STARTED) }
                    his?.let { hide(it); setMaxLifecycle(it, Lifecycle.State.STARTED) }
                }
                Tab.GENERATE -> {
                    gen?.let { show(it); setMaxLifecycle(it, Lifecycle.State.RESUMED) }
                    hide(scan); setMaxLifecycle(scan, Lifecycle.State.STARTED)
                    his?.let { hide(it); setMaxLifecycle(it, Lifecycle.State.STARTED) }
                }
                Tab.HISTORY -> {
                    his?.let { show(it); setMaxLifecycle(it, Lifecycle.State.RESUMED) }
                    hide(scan); setMaxLifecycle(scan, Lifecycle.State.STARTED)
                    gen?.let { hide(it); setMaxLifecycle(it, Lifecycle.State.STARTED) }
                }
            }
        }.commitAllowingStateLoss()
        updateTabUI(target)

    }


    private fun updateTabUI(tab: Tab) {
        val mainColor = ContextCompat.getColor(this, R.color.main_color)
        val normalColor = ContextCompat.getColor(this, R.color.textColor)

        fun style(tv: TextView, selected: Boolean) {
            tv.setTextColor(if (selected) mainColor else normalColor)
            tv.compoundDrawablesRelative.forEach { d ->
                d?.setTint(if (selected) mainColor else normalColor)
            }
        }

        style(binding.tvGenerate, tab == Tab.GENERATE)
        style(binding.tvHistory, tab == Tab.HISTORY)

//        binding.btnQrScan.setColorFilter(
//            if (tab == Tab.SCAN) mainColor else normalColor,
//            android.graphics.PorterDuff.Mode.SRC_IN
//        )
    }


}
