package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.*

data class HologramObject(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = 60f,
    val color: Color = JarvisPrimary,
    val label: String = "Energy Sphere"
)

@Composable
fun JarvisArScreen(viewModel: JarvisViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasCameraPermission = permissions[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasAudioPermission = permissions[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Interactive Physics Objects on Screen
    val objects = remember { mutableStateListOf<HologramObject>() }
    var voicePrompt by remember { mutableStateOf("Tap screen or press buttons to spawn objects & control them with fingers.") }

    // Animation loop for physics movement
    LaunchedEffect(Unit) {
        while (true) {
            val width = 1000f
            val height = 1800f
            for (obj in objects) {
                obj.x += obj.vx
                obj.y += obj.vy
                obj.vx *= 0.98f
                obj.vy *= 0.98f

                if (obj.x < obj.radius || obj.x > width - obj.radius) obj.vx *= -1f
                if (obj.y < obj.radius || obj.y > height - obj.radius) obj.vy *= -1f
            }
            delay(16L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner, cameraSelector, preview
                            )
                        } catch (e: Exception) {
                            // ignore
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(JarvisBackground),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Camera permission required for AR Hologram Vision.", color = JarvisPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        )
                    }) {
                        Text("Grant Permissions")
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val clicked = objects.find {
                                val dx = it.x - offset.x
                                val dy = it.y - offset.y
                                (dx * dx + dy * dy) <= (it.radius * it.radius * 2f)
                            }
                            if (clicked == null && objects.size < 10) {
                                objects.add(
                                    HologramObject(
                                        x = offset.x,
                                        y = offset.y,
                                        vx = (Math.random() * 10 - 5).toFloat(),
                                        vy = (Math.random() * 10 - 5).toFloat(),
                                        color = if (objects.size % 2 == 0) JarvisPrimary else JarvisAccent,
                                        label = "Holo-Sphere #${objects.size + 1}"
                                    )
                                )
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            objects.forEach { obj ->
                                val dx = obj.x - change.position.x
                                val dy = obj.y - change.position.y
                                if (dx * dx + dy * dy < 25000f) {
                                    obj.x += dragAmount.x
                                    obj.y += dragAmount.y
                                    obj.vx = dragAmount.x
                                    obj.vy = dragAmount.y
                                }
                            }
                        }
                    )
                }
        ) {
            for (obj in objects) {
                drawCircle(
                    color = obj.color.copy(alpha = 0.3f),
                    radius = obj.radius * 1.3f,
                    center = Offset(obj.x, obj.y)
                )
                drawCircle(
                    color = obj.color,
                    radius = obj.radius,
                    center = Offset(obj.x, obj.y),
                    style = Stroke(width = 4f)
                )
                drawCircle(
                    color = obj.color.copy(alpha = 0.8f),
                    radius = obj.radius * 0.3f,
                    center = Offset(obj.x, obj.y)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = JarvisSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, JarvisPrimary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AR HOLOGRAPHIC VISION",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisPrimary
                        )
                        Text(
                            text = "Touch screen or voice command to spawn & control objects",
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisOnSurfaceVariant
                        )
                    }
                    IconButton(onClick = { objects.clear() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Clear Objects", tint = JarvisPrimary)
                    }
                }
            }

            Surface(
                color = JarvisSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = voicePrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisAccent
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                objects.add(
                                    HologramObject(
                                        x = 400f,
                                        y = 600f,
                                        vx = 4f,
                                        vy = -6f,
                                        color = JarvisPrimary,
                                        label = "Ball"
                                    )
                                )
                                voicePrompt = "Spawned holographic energy sphere."
                                viewModel.sendMessage("Give me a ball")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisPrimary)
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null, tint = JarvisBackground)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Give Me a Ball", color = JarvisBackground, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                objects.add(
                                    HologramObject(
                                        x = 500f,
                                        y = 700f,
                                        vx = -3f,
                                        vy = 3f,
                                        radius = 90f,
                                        color = JarvisWarning,
                                        label = "Nano Shield"
                                    )
                                )
                                voicePrompt = "Spawned defense shield."
                                viewModel.sendMessage("Give me a shield")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisWarning)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = JarvisBackground)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Spawn Shield", color = JarvisBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
