package com.ejemplos.bars.ui.screens

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.ejemplos.bars.database.Punto
import com.ejemplos.bars.ui.components.Encabezado
import com.ejemplos.bars.ui.components.MensajeEstado
import com.ejemplos.bars.ui.components.Tarjeta
import com.ejemplos.bars.ui.components.AppViewModel
import com.ejemplos.bars.ui.theme.BarsTheme
import java.util.concurrent.Executors
import com.ejemplos.bars.domain.QrDetectionGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pantalla 7: cámara CameraX con lectura de QR de ML Kit y entrada manual auxiliar. */
@Composable
fun EscanerQrScreen(alLeer: (String) -> Unit, alVolver: () -> Unit) {
    val context = LocalContext.current
    val previewMode = LocalInspectionMode.current
    var permisoConcedido by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permisoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permisoConcedido = it }
    LaunchedEffect(previewMode) {
        if (!previewMode && !permisoConcedido) permisoLauncher.launch(Manifest.permission.CAMERA)
    }
    if (permisoConcedido && !previewMode) {
        EscanerQrContenido(alLeer, alVolver, cameraEnabled = true)
    } else {
        EscanerQrContenido(alLeer, alVolver, cameraEnabled = false, pedirPermiso = { permisoLauncher.launch(Manifest.permission.CAMERA) })
    }
}

@Composable
private fun EscanerQrContenido(
    alLeer: (String) -> Unit,
    alVolver: () -> Unit,
    cameraEnabled: Boolean,
    pedirPermiso: (() -> Unit)? = null,
) {
    var codigoManual by rememberSaveable { mutableStateOf("") }
    var estadoCamara by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        Encabezado("Escanea el código QR", "Apunta la cámara al código del punto.", alVolver)
        if (cameraEnabled) {
            CameraQrPreview(alCodigo = alLeer, alEstado = { estado -> estadoCamara = estado })
        } else {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(260.dp)
                    .clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("▦", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Vista de cámara", fontWeight = FontWeight.SemiBold)
                    if (pedirPermiso != null) OutlinedButton(onClick = pedirPermiso) { Text("Permitir cámara") }
                }
            }
        }
        if (estadoCamara.isNotBlank()) {
            Text(estadoCamara, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error)
        }
        Text("Se detectará automáticamente el código QR", modifier = Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center)
        Tarjeta(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text("Probar un código", fontWeight = FontWeight.SemiBold)
            Text("Si la cámara no está disponible, escribe el código QR publicado por el backend.", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            value = codigoManual, onValueChange = { codigoManual = it.uppercase() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            label = { Text("Código QR") }, placeholder = { Text("Ejemplo: SCL-000001") }, singleLine = true,
        )
        Button(onClick = { if (codigoManual.isNotBlank()) alLeer(codigoManual.trim()) }, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text("Validar código")
        }
    }
}

/** Liga CameraX al ciclo de vida y deja que ML Kit lea solo códigos QR. */
@Composable
private fun CameraQrPreview(alCodigo: (String) -> Unit, alEstado: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.encontrarActivity() }
    val latestAlCodigo by rememberUpdatedState(alCodigo)
    val latestEstado by rememberUpdatedState(alEstado)
    val cameraProviderFuture = remember(context) { ProcessCameraProvider.getInstance(context) }
    val previewView = remember(context) { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { QrCodeDecoder() }
    val qrGate = remember { QrDetectionGate() }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val currentProvider = rememberUpdatedState(provider)

    LaunchedEffect(cameraProviderFuture) {
        provider = try {
            withContext(Dispatchers.IO) { cameraProviderFuture.get() }
        } catch (_: Exception) {
            latestEstado("CameraX no pudo inicializar la cámara.")
            null
        }
    }
    LaunchedEffect(provider, lifecycleOwner) {
        val cameraProvider = provider ?: return@LaunchedEffect
        val owner = lifecycleOwner ?: return@LaunchedEffect
        try {
            val preview = CameraXPreview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage == null || qrGate.isCompleted()) {
                    imageProxy.close()
                } else {
                    try {
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        scanner.process(image)
                            .addOnSuccessListener { codigos ->
                                val valor = codigos.firstOrNull()?.rawValue
                                qrGate.accept(valor)?.let(latestAlCodigo)
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    } catch (_: Exception) {
                        imageProxy.close()
                    }
                }
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        } catch (_: Exception) {
            latestEstado("No se pudo enlazar la cámara. Revisa permisos y prueba el ingreso manual.")
        }
    }
    DisposableEffect(scanner, executor) {
        onDispose {
            currentProvider.value?.unbindAll()
            scanner.close()
            executor.shutdown()
        }
    }
    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(280.dp).clip(RoundedCornerShape(24.dp)))
}

/** Recupera la Activity desde los ContextWrapper de Compose para enlazar CameraX. */
private tailrec fun Context.encontrarActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.encontrarActivity()
    else -> null
}

/** Pantalla 10: captura una selfie con la cámara del teléfono y la entrega al historial. */
@Composable
fun SelfieTuristicaScreen(punto: Punto, alGuardar: (android.graphics.Bitmap) -> Unit, alVolver: () -> Unit) {
    var foto by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    if (LocalInspectionMode.current) {
        SelfieTuristicaContenido(punto, foto, alVolver, alCapturar = {}, alGuardar = {}, alReintentar = { foto = null })
    } else {
        val capturaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap -> foto = bitmap }
        SelfieTuristicaContenido(
            punto, foto, alVolver,
            alCapturar = { capturaLauncher.launch(null) },
            alGuardar = { foto?.let(alGuardar) },
            alReintentar = { foto = null },
        )
    }
}

/** Presentación compartida de la captura; el preview no necesita un contrato del sistema. */
@Composable
private fun SelfieTuristicaContenido(
    punto: Punto,
    foto: android.graphics.Bitmap?,
    alVolver: () -> Unit,
    alCapturar: () -> Unit,
    alGuardar: () -> Unit,
    alReintentar: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Encabezado("Selfie turística", "${punto.nombre} · muestra el QR del lugar", alVolver)
        if (foto == null) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFF171717)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📷", style = MaterialTheme.typography.displayLarge)
                    Text("Debe aparecer tu rostro y el código QR", color = androidx.compose.ui.graphics.Color.White, textAlign = TextAlign.Center)
                }
            }
            Button(onClick = alCapturar, modifier = Modifier.fillMaxWidth()) { Text("Abrir cámara") }
        } else {
            Image(bitmap = foto!!.asImageBitmap(), contentDescription = "Vista previa de selfie", modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)))
            Button(onClick = alGuardar, modifier = Modifier.fillMaxWidth()) { Text("Guardar selfie y sumar puntos") }
            OutlinedButton(onClick = alReintentar, modifier = Modifier.fillMaxWidth()) { Text("Volver a tomar") }
        }
    }
}

/** Vista previa separada que nunca solicita permiso ni inicia una cámara real. */
@Preview(showBackground = true, name = "7 · Escáner QR")
@Composable private fun EscanerPreview() = BarsTheme { Surface { EscanerQrContenido({}, {}, cameraEnabled = false) } }

@Preview(showBackground = true, name = "10 · Selfie turística")
@Composable private fun SelfiePreview() = BarsTheme { Surface { SelfieTuristicaScreen(AppViewModel.puntosDeMuestra.first(), {}, {}) } }





