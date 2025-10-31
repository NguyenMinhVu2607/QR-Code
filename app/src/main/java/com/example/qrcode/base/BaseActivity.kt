package com.example.qrcode.base

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import androidx.annotation.CallSuper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewbinding.ViewBinding
import com.example.qrcode.utils.LocaleManager

abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity() {

    protected lateinit var binding: VB
        private set

    /** Bắt buộc: trả về binding từ inflater */
    protected abstract fun createBinding(inflater: LayoutInflater): VB

    /** Nếu muốn status bar icons đậm/nhạt theo nền, override 2 flag này */
    protected open val lightStatusBarIcons: Boolean = false
    protected open val lightNavBarIcons: Boolean = false

    private lateinit var insetsController: WindowInsetsControllerCompat

    override fun attachBaseContext(newBase: Context) {
        // Gói ngữ cảnh với locale đã lưu
        val wrapped = LocaleManager.wrapContext(newBase)
        super.attachBaseContext(wrapped)
    }

    @CallSuper
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = createBinding(layoutInflater)
        setContentView(binding.root)

        // Toàn màn hình, vẽ edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        insetsController = WindowInsetsControllerCompat(window, window.decorView).apply {
            // Vuốt cạnh để tạm hiện bars, tự ẩn lại
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            // Tuỳ chọn icon sáng/tối
            isAppearanceLightStatusBars = lightStatusBarIcons
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                isAppearanceLightNavigationBars = lightNavBarIcons
            }
        }

        hideNavigationBarKeepStatus()
    }

    /** Ẩn status + nav bar (immersive) */
    protected fun hideSystemBars() {
        insetsController.hide(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
        )
    }
    /** Chỉ ẩn thanh điều hướng, giữ status bar trong suốt */
    protected fun hideNavigationBarKeepStatus() {
        // Đặt window edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Cho status bar trong suốt
        window.statusBarColor = android.graphics.Color.TRANSPARENT

        // Controller để điều khiển insets
        val insetsController = WindowInsetsControllerCompat(window, window.decorView).apply {
            // Vuốt cạnh để tạm hiện nav bar
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            // Tuỳ chọn icon sáng/tối
            isAppearanceLightStatusBars = lightStatusBarIcons
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                isAppearanceLightNavigationBars = lightNavBarIcons
            }
        }

        // ❌ chỉ ẩn navigationBars, không ẩn statusBars
        insetsController.hide(WindowInsetsCompat.Type.navigationBars())
    }

    /** Hiện status + nav bar (nếu cần) */
    protected fun showSystemBars() {
        insetsController.show(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
        )
    }

    // Khi activity lấy lại focus → đảm bảo vẫn immersive
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavigationBarKeepStatus()
    }
}