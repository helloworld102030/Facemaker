package com.kai.facemaker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kai.facemaker.shared.ElementType
import com.kai.facemaker.shared.FaceDrawer
import com.kai.facemaker.shared.FaceElement
import com.kai.facemaker.shared.Sync
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import android.content.SharedPreferences
import com.kai.facemaker.shared.FaceLayout
import com.kai.facemaker.shared.Presets
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

private val Palette: List<Int> = listOf(
    0xFFFFFFFF, 0xFFB0BEC5, 0xFF757575, 0xFFFF5252, 0xFFFF9800, 0xFFFFEB3B,
    0xFF69F0AE, 0xFF00BFA5, 0xFF40C4FF, 0xFF448AFF, 0xFFB388FF, 0xFFFF80AB,
    0xFF0D1B2A, 0xFF000000
).map { it.toInt() }

private val Fonts: List<Pair<String, String>> = listOf(
    "sans" to "Sans",
    "light" to "Light",
    "condensed" to "Condensed",
    "serif" to "Serif",
    "mono" to "Mono"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(state: EditorState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("facemaker", 0) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(prefs.getString(Sync.MESSAGE, "").orEmpty()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == Sync.MESSAGE) status = p.getString(key, "").orEmpty()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
            state.save()
        }
    }
    var ambientPreview by remember { mutableStateOf(false) }
    var templatesOpen by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }

    // Autosave shortly after the last change.
    LaunchedEffect(state.layout) {
        delay(400)
        state.save()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Face Maker", style = MaterialTheme.typography.titleLarge)
            Button(
                enabled = !busy,
                onClick = {
                    val design = state.layout
                    state.save()
                    busy = true
                    scope.launch {
                        try {
                            sendToWatch(context.applicationContext, design)
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            val error = "Send failed. " + (ex.message ?: ex.javaClass.simpleName).take(240)
                            prefs.edit().putString(Sync.MESSAGE, error).apply()
                        } finally {
                            busy = false
                            status = prefs.getString(Sync.MESSAGE, "").orEmpty()
                        }
                    }
                }
            ) { Text(if (busy) "Checking design…" else "Send to watch") }
        }
        if (!busy && status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, maxLines = 3,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 8.dp))
        }
        FacePreview(
            layout = state.layout,
            ambient = ambientPreview,
            onMove = { id, dx, dy -> state.move(id, dx, dy) },
            onSelect = { state.selectedId = it },
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .align(Alignment.CenterHorizontally)
        )

        Text(
            "Tap to select  ·  Drag to move",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .padding(top = 6.dp)
                .align(Alignment.CenterHorizontally)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { templatesOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Templates") }
                    DropdownMenu(
                        expanded = templatesOpen,
                        onDismissRequest = { templatesOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Digital") },
                            onClick = {
                                templatesOpen = false
                                state.applyPreset(Presets.digital())
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Analog") },
                            onClick = {
                                templatesOpen = false
                                state.applyPreset(Presets.analog())
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hybrid") },
                            onClick = {
                                templatesOpen = false
                                state.applyPreset(Presets.hybrid())
                            }
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { addOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add element") }
                    DropdownMenu(
                        expanded = addOpen,
                        onDismissRequest = { addOpen = false }
                    ) {
                        for (type in ElementType.values()) {
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    addOpen = false
                                    state.add(type)
                                }
                            )
                        }
                    }
                }
            }

            SwitchRow("Always-on preview", ambientPreview) { ambientPreview = it }

            Text("Elements", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (e in state.layout.elements) {
                    FilterChip(
                        selected = e.id == state.selectedId,
                        onClick = { state.selectedId = e.id },
                        label = { Text(e.type.label) }
                    )
                }
            }

            val sel = state.selected()
            if (sel != null) {
                ElementEditor(
                    e = sel,
                    onChange = { change -> state.update(sel.id, change) },
                    onDelete = { state.remove(sel.id) }
                )
            } else {
                Text("Nothing selected. Add an element or pick one above.")
            }

            Text("Background", style = MaterialTheme.typography.titleMedium)
            ColorPicker(current = state.layout.background) { state.setBackground(it) }
        }
    }
}

@Composable
fun FacePreview(
    layout: FaceLayout,
    ambient: Boolean,
    onMove: (String, Float, Float) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawer = remember { FaceDrawer() }
    var battery by remember { mutableStateOf(phoneBattery(context)) }

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            if (now.second % 30 == 0) battery = phoneBattery(context)
            delay(1000L - now.nano / 1_000_000)
        }
    }

    // Read the newest values inside long-lived gesture handlers without restarting them mid-drag.
    val currentLayout by rememberUpdatedState(layout)
    val currentAmbient by rememberUpdatedState(ambient)
    val currentMove by rememberUpdatedState(onMove)
    val select by rememberUpdatedState(onSelect)
    fun pick(x: Float, y: Float) =
        drawer.hit(currentLayout, x, y, now, battery, currentAmbient)?.also { select(it) }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .border(1.dp, Color(0xFF363C47), CircleShape)
            .clip(CircleShape)
            .pointerInput(Unit) {
                var dragged: String? = null
                detectDragGestures(onDragStart = { offset ->
                    dragged = pick(offset.x / size.width, offset.y / size.height)
                }) { change, dragAmount ->
                    change.consume()
                    val id = dragged
                    if (id != null) {
                        currentMove(id, dragAmount.x / size.width, dragAmount.y / size.height)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    pick(offset.x / size.width, offset.y / size.height)
                }
            }
    ) {
        drawIntoCanvas { canvas ->
            drawer.draw(canvas.nativeCanvas, size.width, size.height, layout, now, battery, ambient)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElementEditor(
    e: FaceElement,
    onChange: ((FaceElement) -> FaceElement) -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(e.type.label, style = MaterialTheme.typography.titleMedium)

        LabeledSlider("Size", e.size, 0.01f..0.5f) { v -> onChange { it.copy(size = v) } }
        LabeledSlider("Position X", e.x, 0f..1f) { v -> onChange { it.copy(x = v) } }
        LabeledSlider("Position Y", e.y, 0f..1f) { v -> onChange { it.copy(y = v) } }

        Text("Color", style = MaterialTheme.typography.labelLarge)
        ColorPicker(current = e.color) { c -> onChange { it.copy(color = c) } }

        if (e.type == ElementType.TEXT || e.type == ElementType.DATE) {
            OutlinedTextField(
                value = e.text,
                onValueChange = { t -> onChange { it.copy(text = t) } },
                label = {
                    Text(if (e.type == ElementType.DATE) "Date pattern, e.g. EEE d MMM" else "Text")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (e.type == ElementType.TIME) {
            SwitchRow("24-hour clock", e.use24h) { v -> onChange { it.copy(use24h = v) } }
            SwitchRow("Show seconds", e.showSeconds) { v -> onChange { it.copy(showSeconds = v) } }
        }

        if (e.type.isText) {
            SwitchRow("Bold", e.bold) { v -> onChange { it.copy(bold = v) } }
            Text("Font", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((key, name) in Fonts) {
                    FilterChip(
                        selected = e.font == key,
                        onClick = { onChange { it.copy(font = key) } },
                        label = { Text(name) }
                    )
                }
            }
        }

        SwitchRow("Show in always-on mode", e.inAmbient) { v -> onChange { it.copy(inAmbient = v) } }

        OutlinedButton(onClick = onDelete) { Text("Delete this element") }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValue: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValue,
            valueRange = range
        )
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
fun ColorPicker(current: Int, onPick: (Int) -> Unit) {
    var hue by remember(current) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(current, hsv)
        mutableStateOf(hsv[0])
    }
    Column {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (c in Palette) {
                val picked = c == current
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            width = if (picked) 3.dp else 1.dp,
                            color = if (picked) Color.White else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { onPick(c) }
                )
            }
        }
        Text("Custom hue   #" + current.toUInt().toString(16).takeLast(6).uppercase(), style = MaterialTheme.typography.labelSmall)
        Slider(
            value = hue,
            onValueChange = { h ->
                hue = h
                onPick(android.graphics.Color.HSVToColor(floatArrayOf(h, 1f, 1f)))
            },
            valueRange = 0f..360f
        )
    }
}
