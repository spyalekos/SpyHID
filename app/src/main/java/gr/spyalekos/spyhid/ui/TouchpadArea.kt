package gr.spyalekos.spyhid.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.spyalekos.spyhid.hid.BluetoothHidController
import gr.spyalekos.spyhid.hid.HidDescriptors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot

private data class TrailPoint(val pos: Offset, val timeMs: Long)

@Composable
fun TouchpadArea(
    sensitivity: Float,
    scrollSpeed: Float,
    invertScroll: Boolean,
    pinchZoomEnabled: Boolean,
    touchTrailEnabled: Boolean,
    isConnected: Boolean,
    hintText: String,
    nightMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val curSensitivity by rememberUpdatedState(sensitivity)
    val curScrollSpeed by rememberUpdatedState(scrollSpeed)
    val curInvertScroll by rememberUpdatedState(invertScroll)
    val curPinchZoom by rememberUpdatedState(pinchZoomEnabled)
    val curTouchTrail by rememberUpdatedState(touchTrailEnabled)

    val trailPoints = remember { mutableStateListOf<TrailPoint>() }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(trailPoints.size) {
        while (trailPoints.isNotEmpty()) {
            val current = System.currentTimeMillis()
            nowMs = current
            trailPoints.removeAll { current - it.timeMs > 1000L }
            if (trailPoints.isNotEmpty()) {
                delay(32L)
            }
        }
    }

    val shape = RoundedCornerShape(if (nightMode) 0.dp else 18.dp)
    val surfaceBrush = if (nightMode) {
        Brush.verticalGradient(listOf(Color.Black, Color.Black))
    } else {
        Brush.verticalGradient(
            listOf(
                SpyColors.Surface,
                Color(0xFF151F30)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(surfaceBrush)
            .border(
                width = if (nightMode) 0.dp else 1.5.dp,
                color = when {
                    nightMode -> Color.Transparent
                    isConnected -> SpyColors.Primary.copy(alpha = 0.50f)
                    else -> SpyColors.SurfaceVariant.copy(alpha = 0.85f)
                },
                shape = shape
            )
            .pointerInput(Unit) {
                var accumX = 0f
                var accumY = 0f
                var accumScroll = 0f
                var accumZoom = 0f
                var lastTapTime = 0L
                var isDraggingHold = false

                awaitPointerEventScope {
                    while (true) {
                        var downTime = 0L
                        var maxPointers = 0
                        var totalMoved = 0f

                        // Wait for first pointer down
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press) {
                                accumX = 0f
                                accumY = 0f
                                accumScroll = 0f
                                accumZoom = 0f
                                downTime = System.currentTimeMillis()
                                maxPointers = event.changes.count { it.pressed }
                                if (downTime - lastTapTime < 260L && maxPointers == 1) {
                                    isDraggingHold = true
                                    BluetoothHidController.setMouseButton(HidDescriptors.MOUSE_LEFT, true)
                                }
                                break
                            }
                        }

                        // Track movement until all fingers lift
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                break
                            }

                            if (pressed.size > maxPointers) {
                                maxPointers = pressed.size
                            }

                            if (pressed.size == 1) {
                                val change = pressed[0]
                                if (curTouchTrail) {
                                    trailPoints.add(TrailPoint(change.position, System.currentTimeMillis()))
                                }
                                val delta = change.position - change.previousPosition
                                if (abs(delta.x) > 250f || abs(delta.y) > 250f) {
                                    change.consume()
                                    continue
                                }
                                totalMoved += abs(delta.x) + abs(delta.y)

                                accumX += delta.x * curSensitivity
                                accumY += delta.y * curSensitivity

                                val ix = accumX.toInt()
                                val iy = accumY.toInt()
                                if (ix != 0 || iy != 0) {
                                    accumX -= ix
                                    accumY -= iy
                                    BluetoothHidController.sendMouseDelta(ix, iy)
                                }
                                change.consume()
                            } else if (pressed.size >= 2) {
                                if (curTouchTrail) {
                                    val t = System.currentTimeMillis()
                                    pressed.forEach { trailPoints.add(TrailPoint(it.position, t)) }
                                }
                                val p0 = pressed[0]
                                val p1 = pressed[1]
                                val prevDist = hypot(
                                    p0.previousPosition.x - p1.previousPosition.x,
                                    p0.previousPosition.y - p1.previousPosition.y
                                )
                                val currDist = hypot(
                                    p0.position.x - p1.position.x,
                                    p0.position.y - p1.position.y
                                )
                                val deltaDist = currDist - prevDist

                                val avgDy = pressed.map { it.position.y - it.previousPosition.y }.average().toFloat()
                                val avgDx = pressed.map { it.position.x - it.previousPosition.x }.average().toFloat()
                                totalMoved += abs(avgDx) + abs(avgDy) + abs(deltaDist)

                                if (curPinchZoom && abs(deltaDist) > abs(avgDy) * 1.15f && abs(deltaDist) > 1.5f) {
                                    accumZoom += deltaDist / 28f
                                    val iz = accumZoom.toInt()
                                    if (iz != 0) {
                                        accumZoom -= iz
                                        BluetoothHidController.sendZoomDelta(iz)
                                    }
                                } else {
                                    val dir = if (curInvertScroll) -1f else 1f
                                    accumScroll += (avgDy / 24f) * curScrollSpeed * dir
                                    val iw = accumScroll.toInt()
                                    if (iw != 0) {
                                        accumScroll -= iw
                                        BluetoothHidController.sendMouseDelta(0, 0, iw)
                                    }
                                }
                                pressed.forEach { it.consume() }
                            }
                        }

                        val upTime = System.currentTimeMillis()
                        val duration = upTime - downTime

                        if (isDraggingHold) {
                            isDraggingHold = false
                            BluetoothHidController.setMouseButton(HidDescriptors.MOUSE_LEFT, false)
                        } else if (totalMoved < 18f) {
                            if (maxPointers == 1 && duration < 230L) {
                                BluetoothHidController.clickMouse(HidDescriptors.MOUSE_LEFT)
                                lastTapTime = upTime
                            } else if (maxPointers >= 2 && duration < 270L) {
                                BluetoothHidController.clickMouse(HidDescriptors.MOUSE_RIGHT)
                            }
                        }

                        accumX = 0f
                        accumY = 0f
                        accumScroll = 0f
                        accumZoom = 0f
                    }
                }
            }
    ) {
        // Subtle touchpad grid dots & ambient center glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!nightMode) {
                val glowRadius = size.minDimension * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SpyColors.Primary.copy(alpha = if (isConnected) 0.08f else 0.035f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )

                val step = 36.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.045f)
                var x = step
                while (x < size.width) {
                    var y = step
                    while (y < size.height) {
                        drawCircle(color = dotColor, radius = 1.5.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }

            if (!nightMode && curTouchTrail && trailPoints.isNotEmpty()) {
                val baseRadius = 10.dp.toPx()
                for (pt in trailPoints) {
                    val age = (nowMs - pt.timeMs).coerceAtLeast(0L)
                    val alpha = (1f - age / 1000f).coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        drawCircle(
                            color = SpyColors.Primary.copy(alpha = alpha * 0.55f),
                            radius = baseRadius * (0.4f + 0.6f * alpha),
                            center = pt.pos
                        )
                    }
                }
            }
        }

        // Faint centered SpyHID watermark logo
        if (!nightMode) {
            val logoAlpha = if (isConnected) 0.14f else 0.085f
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val w = size.width
                    val h = size.height
                    val strokeW = 2.6.dp.toPx()
                    val accentColor = SpyColors.Primary.copy(alpha = logoAlpha * 1.15f)
                    val arcColor = (if (isConnected) SpyColors.Connected else SpyColors.Primary)
                        .copy(alpha = logoAlpha * 1.1f)

                    // Wireless signal arcs above mouse
                    drawArc(
                        color = arcColor,
                        startAngle = 225f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(w * 0.25f, h * 0.04f),
                        size = Size(w * 0.50f, h * 0.28f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = arcColor.copy(alpha = logoAlpha * 0.8f),
                        startAngle = 232f,
                        sweepAngle = 76f,
                        useCenter = false,
                        topLeft = Offset(w * 0.33f, h * 0.13f),
                        size = Size(w * 0.34f, h * 0.20f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Minimalist mouse silhouette
                    val bodyLeft = w * 0.28f
                    val bodyTop = h * 0.28f
                    val bodyW = w * 0.44f
                    val bodyH = h * 0.64f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(bodyW * 0.5f, bodyW * 0.5f),
                        style = Stroke(width = strokeW)
                    )

                    // Scroll wheel
                    val wheelW = w * 0.08f
                    val wheelH = h * 0.16f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset((w - wheelW) / 2f, bodyTop + bodyH * 0.18f),
                        size = Size(wheelW, wheelH),
                        cornerRadius = CornerRadius(wheelW / 2f, wheelW / 2f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "SpyHID",
                    color = SpyColors.Primary.copy(alpha = logoAlpha * 1.25f),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )
                Text(
                    text = "BLUETOOTH HID",
                    color = SpyColors.TextSecondary.copy(alpha = logoAlpha * 0.95f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp
                )
            }
        }

        if (!nightMode && hintText.isNotEmpty()) {
            Text(
                text = hintText,
                color = SpyColors.TextSecondary.copy(alpha = 0.7f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
            )
        }
    }
}
