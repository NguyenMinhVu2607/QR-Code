package com.example.qrcode.ui.fragment

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import com.example.qrcode.base.BaseFragment
import com.example.qrcode.databinding.FragmentScanBinding
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanFragment : BaseFragment<FragmentScanBinding>() {
    private var camera: Camera? = null

    private val TAG = "QR_SCAN"
    private lateinit var analyzerExecutor: ExecutorService
    private var isActiveScan = true
    private val scanner by lazy {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }

    private val reqCamera = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else Log.w(TAG, "Camera permission denied")
    }

    override fun createBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        attachToParent: Boolean,
    ) = FragmentScanBinding.inflate(inflater, container, attachToParent)

    override fun setupView() {
        analyzerExecutor = Executors.newSingleThreadExecutor()
        binding.previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
        binding.btnGallery.setOnClickListener { openGallery() }
        binding.btnFlash.setOnClickListener { toggleFlash() }
        binding.btnSwCamera.setOnClickListener { switchCamera() }
        ensureCameraPermissionAndStart()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        analyzerExecutor.shutdown()
    }

    private fun ensureCameraPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            reqCamera.launch(Manifest.permission.CAMERA)
        }
    }

    private var lensFacing = CameraSelector.LENS_FACING_BACK

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()
            val rotation = binding.previewView.display.rotation

            val preview = Preview.Builder()
                .setTargetRotation(rotation)
                .build().also {
                    it.setSurfaceProvider(binding.previewView.surfaceProvider)
                }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(rotation)
                .build().also { ia ->
                    ia.setAnalyzer(analyzerExecutor) { proxy -> process(proxy) }
                }

            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                provider.unbindAll()
                camera = provider.bindToLifecycle(viewLifecycleOwner, selector, preview, analysis)
            } catch (e: Exception) {
                Log.e(TAG, "bindToLifecycle error", e)
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }


    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun process(imageProxy: ImageProxy) {
        if (!isActiveScan) {
            imageProxy.close(); return
        }
        val mediaImage = imageProxy.image ?: run { imageProxy.close(); return }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val image = InputImage.fromMediaImage(mediaImage, rotation)

        scanner.process(image)
            .addOnSuccessListener { codes ->
                if (codes.isNotEmpty()) {
                    val code = codes.maxBy { it.boundingBox?.width() ?: 0 }
                    val value = code.rawValue
                    code.boundingBox?.let { box ->
                        val vw = binding.previewView.width
                        val vh = binding.previewView.height
                        if (vw == 0 || vh == 0) {
                            binding.previewView.post {
                                val mapped = imageRectToViewUpright(
                                    imageRect = box,
                                    imageW = mediaImage.width,
                                    imageH = mediaImage.height,
                                    rotationDeg = rotation,
                                    viewW = binding.previewView.width,
                                    viewH = binding.previewView.height,
                                    isFrontCamera = (lensFacing == CameraSelector.LENS_FACING_FRONT)
                                )
                                binding.overlay.animateTo(mapped)
                                val finalRect =
                                    if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                        RectF(
                                            binding.previewView.width - mapped.right,
                                            mapped.top,
                                            binding.previewView.width - mapped.left,
                                            mapped.bottom
                                        )
                                    } else mapped
                                binding.overlay.animateTo(finalRect)
                            }
                        } else {
                            val mapped = imageRectToViewUpright(
                                imageRect = box,
                                imageW = mediaImage.width,
                                imageH = mediaImage.height,
                                rotationDeg = rotation,
                                viewW = binding.previewView.width,
                                viewH = binding.previewView.height,
                                isFrontCamera = (lensFacing == CameraSelector.LENS_FACING_FRONT)
                            )
                            binding.overlay.animateTo(mapped)
                            Log.d(
                                TAG,
                                "image: ${mediaImage.width}x${mediaImage.height}, rot=$rotation, view: ${binding.previewView.width}x${binding.previewView.height}, bbox=$box, mapped=$mapped"
                            )

                            val finalRect = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                RectF(
                                    vw - mapped.right,
                                    mapped.top,
                                    vw - mapped.left,
                                    mapped.bottom
                                )
                            } else mapped
                            binding.overlay.animateTo(finalRect)
                        }
                    }

                    if (!value.isNullOrEmpty()) {
                        isActiveScan = false
                        Log.d(TAG, "QR value: $value")
                        // TODO: ở đây bạn sẽ chuyển Activity; hiện tại chỉ Log
                        // Sau 1-2s nếu muốn quét tiếp: isActiveScan = true; binding.overlay.reset()
                    }
                } else {
                    binding.overlay.reset()
                }
            }
            .addOnFailureListener { e -> Log.w(TAG, "scan fail: ${e.message}") }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    /** Map Rect MLKit (đã upright) -> toạ độ PreviewView (FILL_CENTER) */
    private fun imageRectToViewUpright(
        imageRect: Rect,     // barcode.boundingBox từ ML Kit
        imageW: Int,         // mediaImage.width
        imageH: Int,         // mediaImage.height
        rotationDeg: Int,    // imageProxy.imageInfo.rotationDegrees
        viewW: Int,
        viewH: Int,
        isFrontCamera: Boolean = false,
    ): RectF {
        // Ảnh sau khi MLKit "upright": nếu xoay 90/270 thì W<->H đổi chỗ
        val uprightW = if (rotationDeg % 180 == 0) imageW else imageH
        val uprightH = if (rotationDeg % 180 == 0) imageH else imageW

        // Scale kiểu FILL_CENTER
        val scale = kotlin.math.max(
            viewW.toFloat() / uprightW.toFloat(),
            viewH.toFloat() / uprightH.toFloat()
        )
        val dx = (viewW - uprightW * scale) / 2f
        val dy = (viewH - uprightH * scale) / 2f

        // Map bbox -> View
        val mapped = RectF(
            dx + imageRect.left * scale,
            dy + imageRect.top * scale,
            dx + imageRect.right * scale,
            dy + imageRect.bottom * scale
        )

        // Camera trước cần mirror ngang
        if (isFrontCamera) {
            val left = viewW - mapped.right
            val right = viewW - mapped.left
            mapped.set(left, mapped.top, right, mapped.bottom)
        }
        return mapped
    }


    private val pickImage = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val image = InputImage.fromFilePath(requireContext(), it)
                scanner.process(image)
                    .addOnSuccessListener { codes ->
                        if (codes.isNotEmpty()) {
                            val value = codes.first().rawValue
                            Log.d(TAG, "QR từ gallery: $value")
                            // TODO: xử lý kết quả
                        } else {
                            Log.d(TAG, "Không tìm thấy QR trong ảnh")
                        }
                    }
                    .addOnFailureListener { e -> Log.e(TAG, "Scan ảnh lỗi", e) }
            } catch (e: Exception) {
                Log.e(TAG, "openGallery error", e)
            }
        }
    }

    private fun openGallery() {
        pickImage.launch("image/*")
    }

    private fun toggleFlash() {
        camera?.let { cam ->
            if (cam.cameraInfo.hasFlashUnit()) {
                val isOn = cam.cameraInfo.torchState.value == TorchState.ON
                cam.cameraControl.enableTorch(!isOn)
                val color = if (isOn) {
                    ContextCompat.getColor(
                        requireContext(),
                        com.example.qrcode.R.color.textColor
                    )
                } else {
                    ContextCompat.getColor(
                        requireContext(),
                        com.example.qrcode.R.color.main_color
                    )
                }
                ImageViewCompat.setImageTintList(binding.btnFlash, ColorStateList.valueOf(color))
            }
        }
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT
        else
            CameraSelector.LENS_FACING_BACK
        startCamera()
    }

}
