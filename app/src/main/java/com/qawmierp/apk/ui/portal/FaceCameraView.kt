package com.qawmierp.apk.ui.portal

import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qawmierp.apk.core.face.OnDeviceFaceEngine
import java.util.concurrent.Executors

/**
 * CameraX preview + analysis that hands upright frames to [onFrame]
 * (called on the analyzer thread; the receiver must be cheap/throttled and
 * owns recycling the bitmap). Front/back switch rebinds the camera.
 */
@Composable
fun FaceCameraView(
    useFront: Boolean,
    paused: Boolean,
    modifier: Modifier = Modifier,
    torchEnabled: Boolean = false,
    onFlashAvailable: (Boolean) -> Unit = {},
    onFrame: (Bitmap) -> Unit,
    onCameraError: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val latestPaused by rememberUpdatedState(paused)
    val latestOnFrame by rememberUpdatedState(onFrame)
    val latestOnError by rememberUpdatedState(onCameraError)
    val latestOnFlashAvailable by rememberUpdatedState(onFlashAvailable)
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(camera, torchEnabled, useFront) {
        val cam = camera ?: return@LaunchedEffect
        if (!useFront && cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            executor.shutdown()
        }
    }

    key(useFront) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    runCatching {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(executor) { proxy ->
                            try {
                                if (!latestPaused) {
                                    OnDeviceFaceEngine.bitmapFromProxy(proxy, mirrorHorizontal = useFront)?.let { latestOnFrame(it) }
                                }
                            } finally {
                                proxy.close()
                            }
                        }
                        provider.unbindAll()
                        val bound = provider.bindToLifecycle(
                            lifecycleOwner,
                            if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                        camera = bound
                        latestOnFlashAvailable(!useFront && bound.cameraInfo.hasFlashUnit())
                    }.onFailure { latestOnError() }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )
    }
}
