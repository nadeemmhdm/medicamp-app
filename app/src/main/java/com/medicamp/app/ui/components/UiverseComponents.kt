package com.medicamp.app.ui.components

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * From Uiverse.io by andrew-manzyk - https://uiverse.io/andrew-manzyk/smart-ladybug-8
 * MIT License, Copyright (c) andrew-manzyk (Andrew Manzyk)
 */
@Composable
fun OfflineCloudLoader(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val transition = rememberInfiniteTransition(label = "cloudLoader")
    val arrowRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing)
        ),
        label = "cloudArrows"
    )
    val lineOffset by transition.animateFloat(
        initialValue = -10f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing)
        ),
        label = "cloudLines"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloudPulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val scale = w / 100f

        val cloudPath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = (20f - 15f) * scale,
                    top = (60f - 15f) * scale,
                    right = (20f + 15f) * scale,
                    bottom = (60f + 15f) * scale
                )
            )
            val midRadius = 15f + 5f * sin(pulse * Math.PI).toFloat()
            val midCx = 20f + 60f * pulse
            val midCy = 60f - 15f * sin(pulse * Math.PI).toFloat()
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = (midCx - midRadius) * scale,
                    top = (midCy - midRadius) * scale,
                    right = (midCx + midRadius) * scale,
                    bottom = (midCy + midRadius) * scale
                )
            )
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = (80f - 15f) * scale,
                    top = (60f - 15f) * scale,
                    right = (80f + 15f) * scale,
                    bottom = (60f + 15f) * scale
                )
            )
            moveTo(50f * scale, 37.5f * scale)
            lineTo(80f * scale, 75f * scale)
            lineTo(20f * scale, 75f * scale)
            close()
        }

        clipPath(cloudPath) {
            drawRect(color = Color(0xFF4387F4), size = this.size)
            rotate(degrees = -65f, pivot = Offset(w / 2f, h / 2f)) {
                var y = -40f
                while (y <= 140f) {
                    val yy = (y + lineOffset) * scale
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(-50f * scale, yy),
                        end = Offset(150f * scale, yy),
                        strokeWidth = 3.5f * scale
                    )
                    y += 9f
                }
            }
        }

        // Rotating sync arrows inside cloud
        val pivot = Offset(50f * scale, 72.89f * scale)
        rotate(degrees = arrowRotation, pivot = pivot) {
            val arcRadius = 18f * scale
            val arcRect = androidx.compose.ui.geometry.Rect(
                left = pivot.x - arcRadius,
                top = pivot.y - arcRadius,
                right = pivot.x + arcRadius,
                bottom = pivot.y + arcRadius
            )
            drawArc(
                color = Color(0xFF80B1FF),
                startAngle = 200f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF80B1FF),
                startAngle = 20f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round)
            )
        }
    }
}

/*
 * From Uiverse.io by PriyanshuGupta28 - https://uiverse.io/PriyanshuGupta28/rare-panda-30
 * MIT License, Copyright (c) PriyanshuGupta28 (Priyanshu Gupta)
 */
@Composable
fun RarePandaLoader(modifier: Modifier = Modifier, size: Dp = 50.dp) {
    val t = rememberInfiniteTransition(label = "rarePanda")
    val eased by t.animateFloat(0f, 180f, infiniteRepeatable(tween(1000, easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f))), label = "outer")
    val linear by t.animateFloat(0f, 180f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "inner")
    Canvas(modifier.size(size)) {
        val u = this.size.width / 50f
        fun dots(angle: Float, inset: Float, r: Float, color: Color) = rotate(angle) {
            val near = (inset + r) * u
            val far = this.size.width - near
            listOf(Offset(center.x, near), Offset(center.x, far), Offset(far, center.y), Offset(near, center.y))
                .forEach { drawCircle(color, r * 0.92f * u, it) }
        }
        dots(eased, 0f, 6f, Color(0xFF1692F8))
        // second ring: the same blue with hue rotated 45 degrees
        dots(linear, 4f, 4f, Color(0xFF6E7BFF))
    }
}

/*
 * From Uiverse.io by mymiamo - https://uiverse.io/mymiamo/yellow-rattlesnake-26
 * MIT License, Copyright (c) mymiamo (Eray Durupınar)
 */
@Composable
fun MedicampGlassNavBar(
    items: List<NavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xD90B57D0),
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints {
                val tabWidth = (maxWidth - 12.dp - 4.dp * (items.size - 1)) / items.size
                val pillX by androidx.compose.animation.core.animateDpAsState(
                    targetValue = 6.dp + (tabWidth + 4.dp) * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
                    label = "pill"
                )
                Box(Modifier.matchParentSize().padding(vertical = 6.dp)) {
                    Box(
                        Modifier.offset(x = pillX).width(tabWidth).fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp)).background(Color(0xEBFFFFFF))
                    )
                }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.98f else if (selected) 1.12f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "glassNavScale"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = Color.Transparent,
                        animationSpec = tween(200),
                        label = "glassNavBg"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (selected) Color(0xFF007AFF) else Color.White.copy(alpha = 0.92f),
                        animationSpec = tween(200),
                        label = "glassNavFg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bgColor)
                            .clickable(
                                interactionSource = source,
                                indication = null
                            ) { onSelect(index) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier
                                .size(21.dp)
                                .scale(scale)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = fgColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
        }
    }
}

/*
 * From Uiverse.io by AKAspidey01 - https://uiverse.io/AKAspidey01/orange-donkey-78
 * MIT License, Copyright (c) AKAspidey01 (Sai Ganesh)
 */
@Composable
fun AnimatedGoBackButton(
    onClick: () -> Unit,
    label: String = "Go Back",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .width(172.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable {
                if (!expanded) {
                    expanded = true
                    scope.launch {
                        delay(260)
                        onClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val targetWidth = if (expanded) maxWidth - 8.dp else 44.dp
        val pillWidth by animateDpAsState(
            targetValue = targetWidth,
            animationSpec = tween(durationMillis = 280),
            label = "goBackWidth"
        )

        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier.padding(start = 24.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(4.dp)
                .width(pillWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF4ADE80)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = label,
                tint = Color.Black,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun SwipeToConfirmSlider(
    label: String,
    enabled: Boolean = true,
    onSwipedToEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbSize = 48.dp
    val density = LocalDensity.current
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (enabled) Color(0xFF0B57D0).copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                1.dp,
                if (enabled) Color(0xFF0B57D0).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(999.dp)
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxDragPx = with(density) { (maxWidth - thumbSize - 8.dp).toPx().coerceAtLeast(1f) }
        val progress = (dragOffsetPx / maxDragPx).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceAtLeast(0.01f))
                .background(Color(0xFF15803D).copy(alpha = 0.22f))
        )

        Text(
            text = label,
            color = if (enabled) Color(0xFF0B57D0) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 28.dp)
                .alpha(1f - progress * 0.7f)
        )

        Box(
            modifier = Modifier
                .padding(4.dp)
                .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (enabled) Color(0xFF0B57D0) else MaterialTheme.colorScheme.outline)
                .pointerInput(enabled, maxDragPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx >= maxDragPx * 0.82f) {
                                onSwipedToEnd()
                            }
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/*
 * From Uiverse.io by vinodjangid07 - https://uiverse.io/vinodjangid07/thin-duck-22
 * MIT License, Copyright (c) vinodjangid07 (Vinod Jangid)
 */
@Composable
fun UiverseLogoutButton(
    onClick: () -> Unit,
    label: String = "Logout",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val width by animateDpAsState(
        targetValue = if (expanded) 128.dp else 45.dp,
        animationSpec = tween(durationMillis = 280),
        label = "logoutBtnWidth"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "logoutTextAlpha"
    )

    Surface(
        modifier = modifier
            .width(width)
            .height(45.dp)
            .clip(RoundedCornerShape(40.dp))
            .clickable {
                if (!expanded) {
                    expanded = true
                    scope.launch {
                        delay(280)
                        onClick()
                    }
                }
            },
        color = Color(0xFFFF4141),
        shape = RoundedCornerShape(40.dp),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            if (expanded || textAlpha > 0.05f) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    modifier = Modifier.alpha(textAlpha)
                )
            }
        }
    }
}

/*
 * From Uiverse.io by vinodjangid07 - https://uiverse.io/vinodjangid07/heavy-bear-34
 * MIT License, Copyright (c) andrew-demchenk0 (A), vinodjangid07 (Vinod Jangid)
 */
@Composable
fun UiverseShareButton(
    onClick: () -> Unit,
    label: String = "Share",
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .width(126.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF209978))
            .border(1.dp, Color(0xFF81ACA0), RoundedCornerShape(8.dp))
            .clickable {
                if (!pressed) {
                    pressed = true
                    scope.launch {
                        delay(240)
                        pressed = false
                        onClick()
                    }
                }
            }
    ) {
        val iconBoxWidth by animateDpAsState(
            targetValue = if (pressed) maxWidth else 40.dp,
            animationSpec = tween(durationMillis = 260),
            label = "shareIconWidth"
        )

        Box(
            modifier = Modifier
                .width(84.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(iconBoxWidth)
                .fillMaxHeight()
                .background(Color(0xFF17795E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/*
 * From Uiverse.io by adamgiebl - https://uiverse.io/adamgiebl/strong-zebra-87
 * MIT License, Copyright (c) adamgiebl (Adam Giebl)
 */
@Composable
fun NeumorphicParticipantCard(
    fullName: String,
    registrationId: String,
    gender: String,
    subtitle: String,
    statusText: String,
    statusColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (avatarIcon, avatarBg, avatarTint) = when (gender.lowercase()) {
        "female" -> Triple(Icons.Default.Face3, Color(0xFFFCE7F3), Color(0xFFBE185D))
        "male" -> Triple(Icons.Default.Face, Color(0xFFDBEAFE), Color(0xFF1D4ED8))
        else -> Triple(Icons.Default.Person, Color(0xFFE0E7FF), Color(0xFF4338CA))
    }

    val cardBg = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(cardBg)
            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(avatarBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = avatarIcon,
                    contentDescription = gender,
                    tint = avatarTint,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = registrationId,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            StatusPill(text = statusText, color = statusColor)
        }
    }
}

/** MEDCAMP mark with a heartbeat pulse and an expanding ring. */
@Composable
fun AnimatedMedLogo(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "logo")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "pulse")
    Canvas(modifier.size(72.dp)) {
        val beat = 1f + 0.08f * kotlin.math.sin(p * 6.283f * 2f) * (1f - p)
        val r = size.width * 0.34f * beat
        drawCircle(Color(0xFF1692F8).copy(alpha = 0.35f * (1f - p)), size.width * (0.34f + 0.16f * p))
        drawCircle(Color(0xFF0B57D0), r)
        val w = r * 0.34f
        drawLine(Color.White, Offset(center.x - r * 0.55f, center.y), Offset(center.x + r * 0.55f, center.y), w)
        drawLine(Color.White, Offset(center.x, center.y - r * 0.55f), Offset(center.x, center.y + r * 0.55f), w)
    }
}
