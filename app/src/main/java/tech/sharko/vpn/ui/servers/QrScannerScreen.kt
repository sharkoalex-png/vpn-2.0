package tech.sharko.vpn.ui.servers

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import tech.sharko.vpn.R
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.StructuralRule
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType
import java.util.concurrent.Executors

@Composable
fun QrScannerScreen(
    onDecoded: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var delivered by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result -> granted = result }

    LaunchedEffect(Unit) {
        if (!granted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(modifier = modifier.fillMaxSize().background(SharkoTheme.colors.canvas)) {
        StructuralRule(thickness = 2.dp, color = SharkoTheme.colors.lineStrong)
        Text(
            text = stringResource(R.string.qr_title),
            style = SharkoType.sectionTitle,
            color = SharkoTheme.colors.ink,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )
        StructuralRule()
        if (!granted) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.qr_permission_denied),
                    style = SharkoType.body,
                    color = SharkoTheme.colors.inkSecondary
                )
                Spacer(Modifier.height(16.dp))
                SharkoOutlineButton(
                    label = stringResource(R.string.qr_grant_camera),
                    icon = Icons.Rounded.PhotoCamera,
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        val previewView = PreviewView(viewContext).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
                        val executor = Executors.newSingleThreadExecutor()
                        val analyzer = QrAnalyzer { value ->
                            if (!delivered) {
                                delivered = true
                                onDecoded(value)
                            }
                        }
                        cameraProviderFuture.addListener({
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { it.setAnalyzer(executor, analyzer) }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(viewContext))
                        previewView
                    }
                )
            }
            Text(
                text = stringResource(R.string.qr_hint),
                style = SharkoType.mono,
                color = SharkoTheme.colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
        StructuralRule()
        Box(Modifier.padding(20.dp).align(Alignment.Start)) {
            SharkoOutlineButton(
                label = stringResource(R.string.cancel),
                icon = Icons.Rounded.Close,
                onClick = onCancel
            )
        }
    }
}
