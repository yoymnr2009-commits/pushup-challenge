package com.yochanan.pushup

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.yochanan.pushup.databinding.FragmentWorkoutBinding
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.concurrent.Executors
import kotlin.math.min

class WorkoutFragment : Fragment() {
    private var _b: FragmentWorkoutBinding? = null
    private val b get() = _b!!
    private val counter = PushUpCounter()
    private val target get() = Challenge.todayTarget()
    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
    private val executor = Executors.newSingleThreadExecutor()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else
            Toast.makeText(requireContext(), "צריך הרשאת מצלמה כדי לספור", Toast.LENGTH_LONG).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentWorkoutBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()
        counter.downAngle = Store.downAngle(ctx)
        counter.upAngle = Store.upAngle(ctx)
        counter.bodyMinAngle = Store.bodyAngle(ctx)
        counter.restore(Store.countFor(ctx, LocalDate.now()))
        b.overlay.visibility = if (Store.showSkeleton(ctx)) View.VISIBLE else View.GONE
        updateUi()
        b.resetBtn.setOnClickListener {
            counter.reset(); Store.setCount(ctx, LocalDate.now(), 0); updateUi()
        }
        b.manualBtn.setOnClickListener {
            counter.restore(counter.count + 1)
            Store.setCount(ctx, LocalDate.now(), counter.count); updateUi()
        }
        b.flipBtn.setOnClickListener {
            Store.setFrontCamera(ctx, !Store.frontCamera(ctx)); startCamera()
        }
        b.shareBtn.setOnClickListener { shareBadge() }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) startCamera()
        else permLauncher.launch(Manifest.permission.CAMERA)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }

    private fun updateUi() {
        if (_b == null) return
        val done = counter.count
        b.progressText.text = "$done מתוך $target"
        b.progressText.setTextColor(Store.accent(requireContext()))
        b.progressBar.progress = if (target == 0) 100 else min(100, done * 100 / target)
        b.shareBtn.isEnabled = done >= target
        b.status.text = when {
            done >= target -> "היעד הושג! אפשר לשתף אישור מאומת ✓"
            done == 0 -> "הנח את הטלפון מהצד, כל הגוף בפריים"
            else -> "עוד ${target - done} וסיימת להיום"
        }
    }

    private fun startCamera() {
        val ctx = context ?: return
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            if (_b == null) return@addListener
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(b.preview.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(executor) { proxy -> analyze(proxy) }
            val selector = if (Store.frontCamera(ctx))
                CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            try {
                provider.unbindAll()
                provider.bindToLifecycle(viewLifecycleOwner, selector, preview, analysis)
            } catch (e: Exception) {
                Toast.makeText(ctx, "לא הצלחתי לפתוח מצלמה", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    @androidx.camera.core.ExperimentalGetImage
    private fun analyze(proxy: ImageProxy) {
        val media = proxy.image
        if (media == null) { proxy.close(); return }
        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
        detector.process(image)
            .addOnSuccessListener { pose ->
                val lm = pose.allPoseLandmarks
                if (lm.isNotEmpty()) {
                    activity?.runOnUiThread { if (_b != null) b.overlay.setPose(lm, image.width, image.height) }
                    countIfPushUp(pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER),
                        pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW),
                        pose.getPoseLandmark(PoseLandmark.LEFT_WRIST),
                        pose.getPoseLandmark(PoseLandmark.LEFT_HIP),
                        pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE))
                }
            }
            .addOnCompleteListener { proxy.close() }
    }

    private fun countIfPushUp(sh: PoseLandmark?, el: PoseLandmark?, wr: PoseLandmark?,
                              hip: PoseLandmark?, ank: PoseLandmark?) {
        if (sh == null || el == null || wr == null || hip == null || ank == null) return
        if (minOf(sh.inFrameLikelihood, el.inFrameLikelihood, wr.inFrameLikelihood) < 0.5f) return
        val elbow = PushUpCounter.Geometry.angle(
            sh.position.x, sh.position.y, el.position.x, el.position.y, wr.position.x, wr.position.y)
        val body = PushUpCounter.Geometry.angle(
            sh.position.x, sh.position.y, hip.position.x, hip.position.y, ank.position.x, ank.position.y)
        if (counter.onFrame(elbow, body)) {
            val ctx = context ?: return
            Store.setCount(ctx, LocalDate.now(), counter.count)
            if (Store.vibrate(ctx)) {
                (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                    ?.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
            }
            activity?.runOnUiThread { updateUi() }
        }
    }

    private fun shareBadge() {
        val ctx = requireContext()
        val bmp = VerifiedBadge.badgeBitmap(ctx, Store.name(ctx), counter.count)
        val file = File(ctx.cacheDir, "pushup-badge.png")
        FileOutputStream(file).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "שתף אישור מאומת"))
    }
}
