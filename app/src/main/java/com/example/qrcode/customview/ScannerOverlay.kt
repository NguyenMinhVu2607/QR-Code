package com.example.qrcode.customview

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.RenderEffect
import android.graphics.Shader

import android.os.Build
import android.util.AttributeSet
import android.view.View

class ScannerOverlay @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    // ---- Config ----
    private val cutoutRadius = 24f
    private val borderWidth = 6f
    private val borderColor = Color.YELLOW

    // Blur config (API 31+)
    private val blurRadius = 20f          // bạn có thể chỉnh
    private val captureScale = 0.25f      // chụp downscale để nhẹ
    private val captureIntervalMs = 120L  // tần suất cập nhật ảnh nguồn

    // ---- Paints ----
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
        color = borderColor
    }
    // fallback < 31: lớp phủ đen mờ
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        alpha = 120
    }
    // vẽ bitmap blur
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // ---- State ----
    private val currentRect = RectF()
    private var idleRect = RectF()
    private var moveAnim: ValueAnimator? = null

    private var sourceView: View? = null
    private var blurredBitmap: Bitmap? = null
    private var captureRunning = false

    init {
        // để CLEAR/clip hoạt động mượt
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    /** Chỉ định view camera để lấy ảnh nguồn blur (ví dụ: PreviewView) */
    fun setSource(view: View) {
        sourceView = view
        requestBlurCapture()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestBlurCapture()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopBlurCapture()
        blurredBitmap?.recycle()
        blurredBitmap = null
        moveAnim?.cancel()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val size = w * 0.58f
        val left = (w - size) / 2f
        val top = (h - size) / 2.4f
        idleRect.set(left, top, left + size, top + size)
        currentRect.set(idleRect)
        requestBlurCapture()
    }

    override fun onDraw(canvas: Canvas) {
        if (width == 0 || height == 0) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurredBitmap != null) {
            // 1) Vẽ blur chỉ ở vùng ngoài cutout
            val save = canvas.save()
            val path = Path().apply { addRoundRect(currentRect, cutoutRadius, cutoutRadius, Path.Direction.CW) }
            // clipOutPath yêu cầu API 26+
            canvas.clipOutPath(path)

            // Áp blur bằng RenderEffect lên paint khi vẽ bitmap
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                this.setRenderEffect(
                    RenderEffect.createBlurEffect(
                        28f, // radiusX
                        28f, // radiusY
                        Shader.TileMode.CLAMP
                    )
                )
            }


            // Vẽ bitmap blur phóng đầy view
            val src = Rect(0, 0, blurredBitmap!!.width, blurredBitmap!!.height)
            val dst = Rect(0, 0, width, height)
            canvas.drawBitmap(blurredBitmap!!, src, dst, bitmapPaint)

            // clear effect cho lần vẽ khác
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                this.setRenderEffect(
                    null
                )
            }
            canvas.restoreToCount(save)
        } else {
            // < API 31: phủ đen mờ bên ngoài cutout
            val save = canvas.save()
            val path = Path().apply { addRoundRect(currentRect, cutoutRadius, cutoutRadius, Path.Direction.CW) }
            canvas.clipOutPath(path)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
            canvas.restoreToCount(save)
        }

        // 2) Viền khung (không bị blur)
        canvas.drawRoundRect(currentRect, cutoutRadius, cutoutRadius, borderPaint)
    }

    /** Di chuyển/focus tới bbox mới (toạ độ theo View) */
    fun animateTo(target: RectF, duration: Long = 220L) {
        moveAnim?.cancel()
        val start = RectF(currentRect)
        moveAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            this.duration = duration
            addUpdateListener { a ->
                val f = a.animatedFraction
                currentRect.set(
                    lerp(start.left, target.left, f),
                    lerp(start.top, target.top, f),
                    lerp(start.right, target.right, f),
                    lerp(start.bottom, target.bottom, f),
                )
                invalidate()
            }
            start()
        }
    }

    /** Trả về khung mặc định giữa màn */
    fun reset(duration: Long = 180L) = animateTo(idleRect, duration)

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    // ---- Blur capture loop (API 31+) ----
    private fun requestBlurCapture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (!isAttachedToWindow || width == 0 || height == 0) return
        if (!captureRunning) {
            captureRunning = true
            post(captureRunnable)
        }
    }

    private fun stopBlurCapture() {
        captureRunning = false
        removeCallbacks(captureRunnable)
    }

    private val captureRunnable = object : Runnable {
        override fun run() {
            if (!captureRunning) return
            captureBlurSnapshot()
            // lặp lại
            postDelayed(this, captureIntervalMs)
        }
    }

    private fun captureBlurSnapshot() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val src = sourceView ?: return
        if (src.width == 0 || src.height == 0) return

        val bw = (src.width * captureScale).toInt().coerceAtLeast(8)
        val bh = (src.height * captureScale).toInt().coerceAtLeast(8)

        // Tạo/reuse bitmap nhỏ để nhẹ
        if (blurredBitmap == null || blurredBitmap?.width != bw || blurredBitmap?.height != bh) {
            blurredBitmap?.recycle()
            blurredBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        }

        // Vẽ nội dung sourceView vào bitmap nhỏ
        val c = Canvas(blurredBitmap!!)
        c.save()
        val sx = bw / src.width.toFloat()
        val sy = bh / src.height.toFloat()
        c.scale(sx, sy)
        src.draw(c)
        c.restore()

        // Yêu cầu vẽ lại overlay
        invalidate()
    }
}
