package com.jewelintory.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.jewelintory.app.ui.theme.JewelintoryTheme

private const val TAG = "CaptureActivity"

/** Eigene Kamera-Ansicht: startet mit der Rückkamera. Schreibt das JPEG nach EXTRA_OUTPUT. */
class CaptureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val output = outputUri(intent)
        if (output == null) {
            Log.e(TAG, "EXTRA_OUTPUT fehlt")
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }
        setContent {
            JewelintoryTheme {
                CaptureScreen(
                    output = output,
                    onDone = {
                        setResult(Activity.RESULT_OK)
                        finish()
                    },
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }

    private fun outputUri(intent: Intent): Uri? =
        androidx.core.content.IntentCompat.getParcelableExtra(intent, MediaStore.EXTRA_OUTPUT, Uri::class.java)
}

@Composable
private fun CaptureScreen(output: Uri, onDone: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var denied by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LaunchedEffect(Unit) { if (!granted) request.launch(Manifest.permission.CAMERA) }

    when {
        granted -> CameraPreview(output, onDone, onCancel)
        denied -> Message("Ohne Kamera-Berechtigung kann kein Foto aufgenommen werden.", onCancel)
        else -> Box(Modifier.fillMaxSize())
    }
}

@Composable
private fun Message(text: String, onCancel: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text)
        TextButton(onClick = onCancel) { Text("Zurück") }
    }
}

@Composable
private fun CameraPreview(output: Uri, onDone: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            } catch (e: Exception) {
                Log.e(TAG, "Kamera konnte nicht gestartet werden", e)
                error = "Die Rückkamera konnte nicht gestartet werden."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    error?.let {
        Message(it, onCancel)
        return
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    val stream = try {
                        context.contentResolver.openOutputStream(output, "wt")!!
                    } catch (e: Exception) {
                        Log.e(TAG, "Zieldatei nicht beschreibbar", e)
                        error = "Das Foto konnte nicht gespeichert werden."
                        return@Button
                    }
                    imageCapture.takePicture(
                        ImageCapture.OutputFileOptions.Builder(stream).build(),
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                stream.close()
                                onDone()
                            }

                            override fun onError(exception: ImageCaptureException) {
                                stream.close()
                                Log.e(TAG, "Aufnahme fehlgeschlagen", exception)
                                busy = false
                                error = "Das Foto konnte nicht aufgenommen werden."
                            }
                        }
                    )
                }
            ) { Text("Foto aufnehmen") }
            TextButton(onClick = onCancel) { Text("Abbrechen") }
        }
    }
}

/** Ersetzt ACTION_IMAGE_CAPTURE: Die System-Kamera-App entscheidet selbst über die Linse, diese Ansicht nimmt die Rückkamera. */
class TakePictureBackCamera : ActivityResultContract<Uri, Boolean>() {
    override fun createIntent(context: Context, input: Uri): Intent =
        Intent(context, CaptureActivity::class.java).putExtra(MediaStore.EXTRA_OUTPUT, input)

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean = resultCode == Activity.RESULT_OK
}
