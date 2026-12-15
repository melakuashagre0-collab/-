package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.util.PdfHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    title: String,
    filePath: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val coroutineScope = rememberCoroutineScope()

    var pageCount by remember { mutableIntStateOf(0) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
        offset += offsetChange
        if (scale == 1f) offset = Offset.Zero
    }

    // PDF Renderer state holder guarded by a Mutex so rapid page flips or closing never race PdfRenderer
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    val pdfMutex = remember(filePath) { Mutex() }
    val renderSeq = remember(filePath) { AtomicInteger(0) }
    val isDisposed = remember(filePath) { AtomicBoolean(false) }

    fun renderPage(index: Int) {
        val currentRenderer = renderer ?: return
        if (index < 0 || index >= currentRenderer.pageCount || isDisposed.get()) return
        val ticket = renderSeq.incrementAndGet()

        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            var renderedBitmap: Bitmap? = null
            var renderErr: String? = null
            withContext(Dispatchers.IO) {
                pdfMutex.withLock {
                    if (isDisposed.get() || ticket != renderSeq.get()) return@withLock
                    try {
                        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                        val isLowRam = am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 256
                        val maxPageWidth = if (isLowRam) 1280 else 1800
                        val scaleFactor = if (isLowRam) 1.5f else 2.0f

                        currentRenderer.openPage(index).use { page ->
                            val targetWidth = (page.width * scaleFactor).toInt().coerceIn(page.width.coerceAtLeast(1), maxPageWidth)
                            val targetHeight = (page.height * (targetWidth.toFloat() / page.width.coerceAtLeast(1))).toInt().coerceAtLeast(1)
                            val bitmap = try {
                                Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            } catch (_: OutOfMemoryError) {
                                Bitmap.createBitmap(page.width.coerceAtLeast(1), page.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                            }
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            renderedBitmap = bitmap
                        }
                    } catch (e: Exception) {
                        if (!isDisposed.get()) {
                            renderErr = "ገጹን በማሳየት ላይ ችግር አጋጥሟል፡ ${e.localizedMessage}"
                        }
                    }
                }
            }
            if (!isDisposed.get() && ticket == renderSeq.get()) {
                if (renderedBitmap != null) {
                    currentBitmap = renderedBitmap
                    currentPageIndex = index
                    isLoading = false
                } else if (renderErr != null) {
                    errorMessage = renderErr
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(filePath) {
        withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists()) {
                    withContext(Dispatchers.Main) {
                        errorMessage = "የመጽሐፉ ፋይል በስልክዎ ላይ አልተገኘም።"
                        isLoading = false
                    }
                    return@withContext
                }

                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val pdfRenderer = PdfRenderer(descriptor)

                withContext(Dispatchers.Main) {
                    if (isDisposed.get()) {
                        runCatching { pdfRenderer.close() }
                        runCatching { descriptor.close() }
                        return@withContext
                    }
                    pfd = descriptor
                    renderer = pdfRenderer
                    pageCount = pdfRenderer.pageCount
                    renderPage(0)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorMessage = "የPDF ፋይሉን መክፈት አልተቻለም። በሌላ አፕ ለመክፈት ይሞክሩ።"
                    isLoading = false
                }
            }
        }
    }

    DisposableEffect(filePath) {
        onDispose {
            isDisposed.set(true)
            val activeRenderer = renderer
            val activePfd = pfd
            renderer = null
            pfd = null
            coroutineScope.launch(Dispatchers.IO) {
                pdfMutex.withLock {
                    runCatching { activeRenderer?.close() }
                    runCatching { activePfd?.close() }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E293B))
            .testTag("pdf_reader_screen")
    ) {
        // Custom Top Bar for PDF Viewer
        Surface(
            color = SchoolPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ተመለስ",
                            tint = Color.White
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (pageCount > 0) {
                                lang.pick("ገጽ ${currentPageIndex + 1} ከ $pageCount", "Page ${currentPageIndex + 1} of $pageCount")
                            } else {
                                lang.pick("በመጫን ላይ...", "Loading...")
                            },
                            color = Color(0xFFE2E8F0),
                            fontSize = 11.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Zoom In/Out toggle
                    IconButton(
                        onClick = {
                            scale = if (scale > 1.2f) 1f else 1.8f
                            offset = Offset.Zero
                        }
                    ) {
                        Icon(
                            imageVector = if (scale > 1.2f) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                            contentDescription = "ማጉያ",
                            tint = Color.White
                        )
                    }

                    // Open in External Viewer
                    IconButton(
                        onClick = {
                            PdfHelper.openPdfWithSystemViewer(context, filePath, title)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "በሌላ አፕ ክፈት",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // PDF Page Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = lang.pick("ገጹ እየተዘጋጀ ነው...", "Rendering page..."), color = Color.White, fontSize = 13.sp)
                }
            } else if (errorMessage != null) {
                Card(
                    modifier = Modifier.padding(24.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage ?: lang.pick("ስህተት አጋጥሟል", "An error occurred"),
                            color = Color(0xFF1E293B),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                PdfHelper.openPdfWithSystemViewer(context, filePath, title)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary)
                        ) {
                            Text(lang.pick("በስልኩ PDF መተግበሪያ ክፈት", "Open in External PDF App"))
                        }
                    }
                }
            } else if (currentBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(state = transformState),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = currentBitmap!!.asImageBitmap(),
                        contentDescription = "ገጽ ${currentPageIndex + 1}",
                        modifier = Modifier
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }

        // Bottom Navigation Controls
        Surface(
            color = Color(0xFF1E293B),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = {
                        if (currentPageIndex > 0) {
                            renderPage(currentPageIndex - 1)
                        }
                    },
                    enabled = currentPageIndex > 0,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SchoolPrimary,
                        disabledContainerColor = Color(0xFF334155)
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ቀዳሚ",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.pick("ቀዳሚ", "Prev"), fontSize = 12.sp)
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF334155)
                ) {
                    Text(
                        text = lang.pick("ገጽ ${currentPageIndex + 1} / $pageCount", "Page ${currentPageIndex + 1} / $pageCount"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Button(
                    onClick = {
                        if (currentPageIndex < pageCount - 1) {
                            renderPage(currentPageIndex + 1)
                        }
                    },
                    enabled = currentPageIndex < pageCount - 1,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SchoolPrimary,
                        disabledContainerColor = Color(0xFF334155)
                    )
                ) {
                    Text(lang.pick("ቀጣይ", "Next"), fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = lang.pick("ቀጣይ", "Next"),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
