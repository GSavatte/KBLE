package com.example.kble.race

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.kble.ui.theme.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Génère un QR code noir sur fond blanc sous forme d'ImageBitmap. */
fun genererQrBitmap(contenu: String, taillePx: Int=512): ImageBitmap {
    val matrix = QRCodeWriter().encode(contenu,BarcodeFormat.QR_CODE,taillePx,taillePx)
    val pixels = IntArray(taillePx * taillePx) { i ->
        val x=i%taillePx
        val y=i/taillePx
        if (matrix[x,y]) AndroidColor.BLACK else AndroidColor.WHITE
    }
    return Bitmap.createBitmap(pixels,taillePx,taillePx,Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Pop-up caméra simple pour scanner un QR code et récupérer le code du lobby. */
@Composable
fun QrCodeScannerDialog(
    onCodeDetecte: (String) -> Unit,
    onFermer: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionOk by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionOk = granted }

    LaunchedEffect(Unit) {
        if (!permissionOk) permLauncher.launch(Manifest.permission.CAMERA)
    }

    AlertDialog(
        onDismissRequest = onFermer,
        containerColor = KbleSurface,
        title = { Text("Scanner le QR Code", color = Color.White) },
        text = {
            if (!permissionOk) {
                Text("Permission caméra requise pour scanner le QR code.", color = KbleTextMuted)
            } else {
                val dejaTrouve = remember { AtomicBoolean(false) }
                val previewView = remember { PreviewView(context) }

                DisposableEffect(Unit) {
                    val executor = Executors.newSingleThreadExecutor()
                    val future = ProcessCameraProvider.getInstance(context)
                    var provider: ProcessCameraProvider? = null
                    val reader = QRCodeReader()
                    val hints = mapOf(
                        DecodeHintType.TRY_HARDER to true,
                        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
                    )

                    future.addListener({
                        provider = future.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also {
                                it.setAnalyzer(executor) { image ->
                                    try {
                                        if (dejaTrouve.get()) return@setAnalyzer
                                        val plane = image.planes[0]
                                        val w = image.width
                                        val h = image.height
                                        val yBytes = ByteArray(w * h)
                                        val buf = plane.buffer
                                        if (plane.rowStride == w) {
                                            buf.get(yBytes)
                                        } else {
                                            for (row in 0 until h) {
                                                buf.position(row * plane.rowStride)
                                                buf.get(yBytes, row * w, w)
                                            }
                                        }
                                        val source = PlanarYUVLuminanceSource(yBytes, w, h, 0, 0, w, h, false)
                                        val resultat = reader.decode(BinaryBitmap(HybridBinarizer(source)), hints)
                                        val texte = resultat.text?.trim()?.uppercase().orEmpty()
                                        if (texte.isNotEmpty() && dejaTrouve.compareAndSet(false, true)) {
                                            ContextCompat.getMainExecutor(context).execute {
                                                onCodeDetecte(texte)
                                            }
                                        }
                                    } catch (_: Exception) {
                                        //aucun qr code détecté sur cette frame
                                    } finally {
                                        reader.reset()
                                        image.close()
                                    }
                                }
                            }
                        try {
                            provider?.unbindAll()
                            provider?.bindToLifecycle(lifecycleOwner,CameraSelector.DEFAULT_BACK_CAMERA,preview,analysis)
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        provider?.unbindAll()
                        executor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, KbleMagenta, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onFermer) {
                Text("Fermer", color = KbleMint)
            }
        }
    )
}
