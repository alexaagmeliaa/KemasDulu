package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class IdentityScannerActivity : BaseActivity() {

    private lateinit var textureView: TextureView
    private lateinit var viewCardFrame: View
    private lateinit var tvScanGuide: TextView
    private lateinit var btnCapture: AppCompatButton
    private lateinit var btnTypeKtp: AppCompatButton
    private lateinit var btnTypePelajar: AppCompatButton
    private lateinit var btnTypeMahasiswa: AppCompatButton

    private var selectedType = "KTP"
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var previewSize: Size = Size(1920, 1080)
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var containerWidth = 0
    private var containerHeight = 0

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (textureView.isAvailable) {
                openCamera()
            }
        } else {
            Toast.makeText(
                this,
                getString(R.string.x_scan_perm),
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_identity_scanner)

        textureView = findViewById(R.id.tvCameraPreview)
        viewCardFrame = findViewById(R.id.viewCardFrame)
        tvScanGuide = findViewById(R.id.tvScanGuide)
        btnCapture = findViewById(R.id.btnCapture)
        btnTypeKtp = findViewById(R.id.btnTypeKtp)
        btnTypePelajar = findViewById(R.id.btnTypePelajar)
        btnTypeMahasiswa = findViewById(R.id.btnTypeMahasiswa)

        findViewById<View>(R.id.btnCloseScanner).setOnClickListener { finish() }

        btnTypeKtp.setOnClickListener { pilihJenisKartu("KTP") }
        btnTypePelajar.setOnClickListener { pilihJenisKartu("Kartu Pelajar") }
        btnTypeMahasiswa.setOnClickListener { pilihJenisKartu("Kartu Mahasiswa") }
        pilihJenisKartu(intent.getStringExtra(EXTRA_IDENTITY_TYPE) ?: "KTP")

        btnCapture.setOnClickListener { ambilDanCropFoto() }
    }

    override fun onResume() {
        super.onResume()
        startBackgroundThread()
        if (textureView.isAvailable) {
            if (containerWidth == 0) {
                containerWidth = textureView.width
                containerHeight = textureView.height
            }
            cekIzinDanBukaKamera()
        } else {
            textureView.surfaceTextureListener = surfaceListener
        }
    }

    override fun onPause() {
        closeCamera()
        stopBackgroundThread()
        super.onPause()
    }

    private fun pilihJenisKartu(jenis: String) {
        selectedType = jenis
        val tombol = mapOf(
            "KTP" to btnTypeKtp,
            "Kartu Pelajar" to btnTypePelajar,
            "Kartu Mahasiswa" to btnTypeMahasiswa
        )
        tombol.forEach { (nama, btn) ->
            val aktif = nama == jenis
            btn.setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
            btn.setTextColor(getColor(if (aktif) R.color.white else R.color.green_dark))
        }
        tvScanGuide.text = getString(R.string.x_scan_guide, Labels.kartu(this, jenis))
        btnCapture.text = getString(R.string.x_scan_capture, Labels.kartu(this, jenis))
    }

    private val surfaceListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            if (containerWidth == 0) {
                containerWidth = width
                containerHeight = height
            }
            cekIzinDanBukaKamera()
        }

        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true

        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
    }

    private fun cekIzinDanBukaKamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            openCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    @SuppressLint("MissingPermission")
    private fun openCamera() {
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull() ?: return

            val characteristics = manager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val choices = map?.getOutputSizes(SurfaceTexture::class.java)
            if (!choices.isNullOrEmpty()) {
                previewSize = choices
                    .filter { it.width <= 1920 && it.height <= 1920 }
                    .maxByOrNull { it.width * it.height } ?: choices[0]
            }

            sesuaikanUkuranPreview()

            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreview()
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    runOnUiThread {
                        Toast.makeText(
                            this@IdentityScannerActivity,
                            getString(R.string.x_cam_open_fail),
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.x_cam_na), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun sesuaikanUkuranPreview() {
        if (containerWidth == 0 || containerHeight == 0) return
        val rotatedWidth = previewSize.height.toFloat()
        val rotatedHeight = previewSize.width.toFloat()
        val scale = max(containerWidth / rotatedWidth, containerHeight / rotatedHeight)
        val targetW = (rotatedWidth * scale).roundToInt()
        val targetH = (rotatedHeight * scale).roundToInt()

        runOnUiThread {
            textureView.layoutParams = FrameLayout.LayoutParams(targetW, targetH, Gravity.CENTER)
        }
    }

    private fun startPreview() {
        val camera = cameraDevice ?: return
        val texture = textureView.surfaceTexture ?: return
        texture.setDefaultBufferSize(previewSize.width, previewSize.height)
        val surface = Surface(texture)

        try {
            val requestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                set(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
            }

            camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (cameraDevice == null) return
                        captureSession = session
                        try {
                            session.setRepeatingRequest(requestBuilder.build(), null, backgroundHandler)
                        } catch (_: Exception) {
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        runOnUiThread {
                            Toast.makeText(
                                this@IdentityScannerActivity,
                                getString(R.string.x_cam_preview_fail),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                backgroundHandler
            )
        } catch (_: Exception) {
        }
    }

    private fun ambilDanCropFoto() {
        val fullBitmap = textureView.bitmap ?: run {
            Toast.makeText(this, getString(R.string.x_cam_not_ready), Toast.LENGTH_SHORT).show()
            return
        }

        val previewLoc = IntArray(2)
        val frameLoc = IntArray(2)
        textureView.getLocationInWindow(previewLoc)
        viewCardFrame.getLocationInWindow(frameLoc)

        val scaleX = fullBitmap.width.toFloat() / textureView.width.coerceAtLeast(1)
        val scaleY = fullBitmap.height.toFloat() / textureView.height.coerceAtLeast(1)

        val cropLeft = ((frameLoc[0] - previewLoc[0]) * scaleX).roundToInt().coerceIn(0, fullBitmap.width - 1)
        val cropTop = ((frameLoc[1] - previewLoc[1]) * scaleY).roundToInt().coerceIn(0, fullBitmap.height - 1)
        val cropWidth = (viewCardFrame.width * scaleX).roundToInt().coerceIn(1, fullBitmap.width - cropLeft)
        val cropHeight = (viewCardFrame.height * scaleY).roundToInt().coerceIn(1, fullBitmap.height - cropTop)

        val croppedBitmap = Bitmap.createBitmap(fullBitmap, cropLeft, cropTop, cropWidth, cropHeight)

        try {
            val folder = File(filesDir, "identity_jaminan").apply { if (!exists()) mkdirs() }
            val safeType = selectedType.lowercase(Locale.US).replace(" ", "_")
            val outputFile = File(folder, "scan_${safeType}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }

            setResult(
                RESULT_OK,
                Intent().apply {
                    putExtra(EXTRA_IMAGE_PATH, outputFile.absolutePath)
                    putExtra(EXTRA_IDENTITY_TYPE, selectedType)
                }
            )
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.x_scan_save_fail), Toast.LENGTH_SHORT).show()
        }
    }

    private fun closeCamera() {
        captureSession?.close()
        captureSession = null
        cameraDevice?.close()
        cameraDevice = null
    }

    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("IdentityCameraThread").also { it.start() }
        backgroundHandler = Handler(backgroundThread!!.looper)
    }

    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join()
        } catch (_: InterruptedException) {
        }
        backgroundThread = null
        backgroundHandler = null
    }

    companion object {
        const val EXTRA_IMAGE_PATH = "EXTRA_IMAGE_PATH"
        const val EXTRA_IDENTITY_TYPE = "EXTRA_IDENTITY_TYPE"
    }
}