package com.indra.orbit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val homeSignal = mutableIntStateOf(0)
private val iconCache = HashMap<String, ImageBitmap>()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OrbitApp() }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeSignal.intValue++
    }
}

data class AppItem(val label: String, val pkg: String)

fun loadApps(ctx: Context): List<AppItem> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .filter { it.pkg != ctx.packageName }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

fun launch(ctx: Context, pkg: String) {
    ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { ctx.startActivity(it) }
}

@Composable
fun AppIcon(pkg: String, size: Dp) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(iconCache[pkg], pkg) {
        if (value == null) {
            value = withContext(Dispatchers.Default) {
                runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(120, 120).asImageBitmap() }.getOrNull()
            }?.also { iconCache[pkg] = it }
        }
    }
    Box(Modifier.size(size)) { bmp?.let { Image(it, null, Modifier.fillMaxSize()) } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("orbit", Context.MODE_PRIVATE) }
    var gta by remember { mutableStateOf(prefs.getBoolean("gta", false)) }
    var pins by remember { mutableStateOf(prefs.getString("pins", "")!!.split(",").filter { it.isNotEmpty() }) }
    var apps by remember { mutableStateOf(listOf<AppItem>()) }
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }

    LaunchedEffect(drawer) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }
    LaunchedEffect(homeSignal.intValue) { drawer = false; settings = false }

    val pink = Color(0xFFFF4FA3)
    val purple = Color(0xFF9B5CFF)
    val bg = if (gta) listOf(Color(0xFF1B0B3A), Color(0xFF7B2CBF), Color(0xFFFF3D8B), Color(0xFFFF9E4A))
    else listOf(Color(0xFF0B0614), Color(0xFF1A0B2E), Color(0xFF2A0F3F))
    val glass = Color.White.copy(alpha = 0.10f)
    val glassBorder = Color.White.copy(alpha = 0.18f)

    fun togglePin(pkg: String) {
        pins = when {
            pkg in pins -> pins - pkg
            pins.size < 5 -> pins + pkg
            else -> { Toast.makeText(ctx, "Dock full (5 apps)", Toast.LENGTH_SHORT).show(); pins }
        }
        prefs.edit().putString("pins", pins.joinToString(",")).apply()
    }

    BackHandler(true) { }
    BackHandler(drawer) { drawer = false }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(bg))
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -120f) drawer = true },
                    onVerticalDrag = { _, d -> total += d }
                )
            }
    ) {
        if (gta) {
            Canvas(Modifier.align(Alignment.Center).offset(y = 120.dp).size(240.dp).alpha(0.85f)) {
                drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFC857), Color(0xFFFF3D8B))))
                for (k in 1..6) {
                    val y = size.height * (0.45f + k * 0.085f)
                    drawLine(Color(0xFF1B0B3A), Offset(0f, y), Offset(size.width, y), strokeWidth = k * 2.2f)
                }
            }
        }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("ORBIT", color = if (gta) Color.White else purple, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 6.sp, modifier = Modifier.weight(1f))
                Text("⚙", color = Color.White, fontSize = 22.sp,
                    modifier = Modifier.clickable { settings = true }.padding(8.dp))
            }
            Spacer(Modifier.height(40.dp))
            val now by produceState(Date()) { while (true) { value = Date(); delay(10_000) } }
            Text(SimpleDateFormat("hh:mm", Locale.getDefault()).format(now), color = Color.White,
                fontSize = 76.sp, fontWeight = FontWeight.Thin)
            Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now),
                color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text("▲  Swipe up for apps", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { drawer = true }.padding(8.dp))
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(glass)
                    .border(1.dp, glassBorder, RoundedCornerShape(28.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (pins.isEmpty()) Text("Long-press an app in the drawer to pin it here",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                pins.forEach { p ->
                    Box(Modifier.combinedClickable(onClick = { launch(ctx, p) }, onLongClick = { togglePin(p) })) {
                        AppIcon(p, 54.dp)
                    }
                }
            }
        }

        AnimatedVisibility(drawer, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            var q by remember { mutableStateOf("") }
            val list = apps.filter { it.label.contains(q, ignoreCase = true) }
            Column(
                Modifier.fillMaxSize()
                    .background(if (gta) Color(0xF21B0B3A) else Color(0xF20B0614))
                    .systemBarsPadding().imePadding().padding(16.dp)
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp)
                    .clip(CircleShape).background(glassBorder).clickable { drawer = false })
                Spacer(Modifier.height(14.dp))
                BasicTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(pink),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(glass)
                        .border(1.dp, glassBorder, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        if (q.isEmpty()) Text("Search apps", color = Color.White.copy(alpha = 0.5f), fontSize = 16.sp)
                        inner()
                    }
                )
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize()) {
                    items(list, key = { it.pkg }) { a ->
                        Column(
                            Modifier.padding(vertical = 10.dp).combinedClickable(
                                onClick = { launch(ctx, a.pkg); drawer = false },
                                onLongClick = { togglePin(a.pkg) }
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIcon(a.pkg, 52.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(a.label, color = Color.White, fontSize = 11.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    if (settings) {
        AlertDialog(
            onDismissRequest = { settings = false },
            containerColor = Color(0xFF1A0B2E),
            confirmButton = { TextButton(onClick = { settings = false }) { Text("Done", color = pink) } },
            title = { Text("Orbit Settings", color = Color.White) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("GTA VI theme", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(
                        checked = gta,
                        onCheckedChange = { gta = it; prefs.edit().putBoolean("gta", it).apply() },
                        colors = SwitchDefaults.colors(checkedTrackColor = pink)
                    )
                }
            }
        )
    }
}
