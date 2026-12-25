package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SplashWhite = Color(0xFFFFFFFF)
private val SplashSoftMist = Color(0xFFF3FAF6)
private val SplashDeepGreen = Color(0xFF073623)
private val SplashPrimaryGreen = Color(0xFF16A34A)
private val SplashEmerald = Color(0xFF15803D)
private val SplashBrightGreen = Color(0xFF4ADE80)
private val SplashMintSoft = Color(0xFFCDE9D8)
private val SplashMintRim = Color(0xFFAADBBF)
private val SplashSubtitle = Color(0xFF3E594D)
private val SplashFooter = Color(0xFF495A53)
private val SplashSaffron = Color(0xFFF59E0B)
private val SplashSaffronDeep = Color(0xFFEA580C)
private val SplashDivider = Color(0xFFC4D3CB)

private const val AUTO_ADVANCE_DURATION_MS = 5000

@Composable
fun CluaySplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hasFinished by remember { mutableStateOf(false) }
    var isReady by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!hasFinished) {
            hasFinished = true
            onFinished()
        }
    }

    // Choreographed entrance animatables
    val headerAlpha = remember { Animatable(0f) }
    val headerOffset = remember { Animatable(24f) }
    val waveAlpha = remember { Animatable(0f) }
    val waveScale = remember { Animatable(0.88f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineOffset = remember { Animatable(28f) }
    val ctaAlpha = remember { Animatable(0f) }
    val autoProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient")
    val chakraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chakra_spin"
    )
    val ribbonBreath by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ribbon_breath"
    )

    LaunchedEffect(Unit) {
        launch {
            headerAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            headerOffset.animateTo(0f, tween(580, easing = FastOutSlowInEasing))
        }
        launch {
            waveAlpha.animateTo(1f, tween(650, delayMillis = 120, easing = FastOutSlowInEasing))
        }
        launch {
            waveScale.animateTo(1f, tween(760, delayMillis = 120, easing = FastOutSlowInEasing))
        }
        launch {
            taglineAlpha.animateTo(1f, tween(560, delayMillis = 280, easing = FastOutSlowInEasing))
        }
        launch {
            taglineOffset.animateTo(0f, tween(620, delayMillis = 280, easing = FastOutSlowInEasing))
        }
        launch {
            ctaAlpha.animateTo(1f, tween(500, delayMillis = 480, easing = FastOutSlowInEasing))
        }

        // Smooth visual progress bar until automatic transition into Calculator
        autoProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = AUTO_ADVANCE_DURATION_MS, easing = LinearEasing)
        )
        isReady = true
        finishOnce()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SplashWhite, SplashWhite, SplashSoftMist)
                )
            )
            .testTag("cluay_splash_screen")
    ) {
        // Silky corner curves + subtle layered waves matching Cluay Calculator brand art
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left layered pastel green arc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFBFE6CE).copy(alpha = 0.72f),
                        Color(0xFFE0F4E8).copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(-w * 0.04f, -h * 0.02f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(-w * 0.04f, -h * 0.02f)
            )
            drawCircle(
                color = SplashWhite.copy(alpha = 0.62f),
                radius = w * 0.36f,
                center = Offset(w * 0.02f, -h * 0.05f)
            )

            // Bottom-right layered pastel green arc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFB5E3C7).copy(alpha = 0.68f),
                        Color(0xFFDCF2E5).copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 1.04f, h * 1.01f),
                    radius = w * 0.66f
                ),
                radius = w * 0.66f,
                center = Offset(w * 1.04f, h * 1.01f)
            )
            drawCircle(
                color = SplashWhite.copy(alpha = 0.45f),
                radius = w * 0.28f,
                center = Offset(w * 1.05f, h * 1.02f)
            )
        }

        // Ultra-subtle periphery math symbols for unmistakable Calculator craft
        FloatingMathGlyph(
            symbol = "+",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 28.dp, end = 28.dp)
                .graphicsLayer { alpha = headerAlpha.value * 0.14f }
        )
        FloatingMathGlyph(
            symbol = "√",
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 132.dp, start = 24.dp)
                .graphicsLayer { alpha = headerAlpha.value * 0.11f }
        )
        FloatingMathGlyph(
            symbol = "×",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 128.dp, start = 26.dp)
                .graphicsLayer { alpha = taglineAlpha.value * 0.11f }
        )
        FloatingMathGlyph(
            symbol = "÷",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 148.dp, end = 26.dp)
                .graphicsLayer { alpha = taglineAlpha.value * 0.11f }
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isCompactHeight = maxHeight < 640.dp
            val titleSize = if (isCompactHeight) 42.sp else 52.sp
            val heroHeight = if (isCompactHeight) 195.dp else 255.dp
            val sloganSize = if (isCompactHeight) 27.sp else 32.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Brand Header: — Cluay — / Calculator / Precision for Everyday India
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(top = if (isCompactHeight) 16.dp else 36.dp, start = 24.dp, end = 24.dp)
                        .graphicsLayer {
                            alpha = headerAlpha.value
                            translationY = headerOffset.value
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(0.84f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, SplashPrimaryGreen.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Text(
                            text = stringResource(R.string.splash_brand_top),
                            fontSize = if (isCompactHeight) 26.sp else 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = SplashEmerald,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SplashPrimaryGreen.copy(alpha = 0.85f), Color.Transparent)
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = titleSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp,
                        color = SplashDeepGreen,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.splash_tagline),
                        fontSize = if (isCompactHeight) 15.sp else 17.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                        color = SplashSubtitle,
                        textAlign = TextAlign.Center
                    )
                }

                // Centerpiece: Slowly Rotating Mint Ashoka Chakra + Layered Tricolor Silk Ribbons
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .graphicsLayer {
                            alpha = waveAlpha.value
                            scaleX = waveScale.value
                            scaleY = waveScale.value
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val sway = ribbonBreath * (h * 0.018f)
                    val chakraCenter = Offset(w * 0.5f, h * 0.43f)
                    val chakraOuterR = minOf(w, h) * 0.39f
                    val chakraInnerR = chakraOuterR * 0.80f
                    val hubR = chakraOuterR * 0.16f

                    // Soft radial halo behind chakra
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFDFF4E7).copy(alpha = 0.72f),
                                Color.Transparent
                            ),
                            center = chakraCenter,
                            radius = chakraOuterR * 1.38f
                        ),
                        radius = chakraOuterR * 1.38f,
                        center = chakraCenter
                    )

                    // Rotating 24-spoke Ashoka Chakra
                    rotate(degrees = chakraRotation, pivot = chakraCenter) {
                        drawCircle(
                            color = SplashMintSoft,
                            radius = chakraOuterR,
                            center = chakraCenter,
                            style = Stroke(width = chakraOuterR * 0.105f)
                        )
                        drawCircle(
                            color = SplashMintRim.copy(alpha = 0.65f),
                            radius = chakraInnerR,
                            center = chakraCenter,
                            style = Stroke(width = chakraOuterR * 0.025f)
                        )
                        drawCircle(
                            color = SplashMintSoft,
                            radius = hubR,
                            center = chakraCenter
                        )

                        for (i in 0 until 24) {
                            val angleRad = (i * 15.0) * PI / 180.0
                            val startX = chakraCenter.x + (hubR * 0.85f) * cos(angleRad).toFloat()
                            val startY = chakraCenter.y + (hubR * 0.85f) * sin(angleRad).toFloat()
                            val endX = chakraCenter.x + (chakraOuterR - chakraOuterR * 0.05f) * cos(angleRad).toFloat()
                            val endY = chakraCenter.y + (chakraOuterR - chakraOuterR * 0.05f) * sin(angleRad).toFloat()
                            drawLine(
                                color = SplashMintRim.copy(alpha = 0.85f),
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = chakraOuterR * 0.042f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Soft saffron upper silk haze
                    val saffronBack = Path().apply {
                        moveTo(0f, h * 0.62f + sway * 0.5f)
                        cubicTo(w * 0.24f, h * 0.34f - sway, w * 0.48f, h * 0.80f + sway, w, h * 0.17f - sway * 0.6f)
                        lineTo(w, h * 0.36f - sway * 0.4f)
                        cubicTo(w * 0.56f, h * 0.94f + sway, w * 0.26f, h * 0.52f - sway, 0f, h * 0.72f + sway * 0.4f)
                        close()
                    }
                    drawPath(
                        path = saffronBack,
                        brush = Brush.horizontalGradient(
                            listOf(
                                SplashSaffron.copy(alpha = 0.32f),
                                SplashSaffronDeep.copy(alpha = 0.78f),
                                SplashSaffron.copy(alpha = 0.55f)
                            )
                        )
                    )

                    // Crisp saffron crest ribbon
                    val saffronMain = Path().apply {
                        moveTo(0f, h * 0.60f + sway * 0.4f)
                        cubicTo(w * 0.26f, h * 0.44f - sway * 0.8f, w * 0.50f, h * 0.86f + sway * 0.8f, w, h * 0.25f - sway * 0.5f)
                        lineTo(w, h * 0.35f - sway * 0.4f)
                        cubicTo(w * 0.52f, h * 0.92f + sway * 0.7f, w * 0.24f, h * 0.56f - sway * 0.7f, 0f, h * 0.66f + sway * 0.3f)
                        close()
                    }
                    drawPath(
                        path = saffronMain,
                        brush = Brush.horizontalGradient(
                            listOf(
                                SplashSaffron.copy(alpha = 0.6f),
                                SplashSaffronDeep.copy(alpha = 0.96f),
                                SplashSaffron.copy(alpha = 0.84f)
                            )
                        )
                    )

                    // Luminous white separating wave
                    val whiteBand = Path().apply {
                        moveTo(0f, h * 0.66f + sway * 0.3f)
                        cubicTo(w * 0.24f, h * 0.56f - sway * 0.7f, w * 0.52f, h * 0.92f + sway * 0.7f, w, h * 0.35f - sway * 0.4f)
                        lineTo(w, h * 0.50f - sway * 0.3f)
                        cubicTo(w * 0.58f, h * 0.99f + sway * 0.6f, w * 0.28f, h * 0.60f - sway * 0.6f, 0f, h * 0.74f + sway * 0.3f)
                        close()
                    }
                    drawPath(path = whiteBand, color = SplashWhite.copy(alpha = 0.96f))

                    // Vibrant green main silk ribbon
                    val greenMain = Path().apply {
                        moveTo(0f, h * 0.74f + sway * 0.3f)
                        cubicTo(w * 0.28f, h * 0.58f - sway * 0.6f, w * 0.58f, h * 0.98f + sway * 0.6f, w, h * 0.50f - sway * 0.3f)
                        lineTo(w, h * 0.67f - sway * 0.2f)
                        cubicTo(w * 0.60f, h * 1.05f + sway * 0.5f, w * 0.30f, h * 0.70f - sway * 0.5f, 0f, h * 0.81f + sway * 0.2f)
                        close()
                    }
                    drawPath(
                        path = greenMain,
                        brush = Brush.horizontalGradient(
                            listOf(
                                SplashBrightGreen.copy(alpha = 0.70f),
                                SplashPrimaryGreen,
                                SplashEmerald
                            )
                        )
                    )

                    // Soft mint trailing ribbon
                    val greenTrail = Path().apply {
                        moveTo(0f, h * 0.81f + sway * 0.2f)
                        cubicTo(w * 0.30f, h * 0.70f - sway * 0.5f, w * 0.60f, h * 1.05f + sway * 0.5f, w, h * 0.67f - sway * 0.2f)
                        lineTo(w, h * 0.80f)
                        cubicTo(w * 0.62f, h * 1.09f + sway * 0.3f, w * 0.30f, h * 0.82f - sway * 0.3f, 0f, h * 0.87f)
                        close()
                    }
                    drawPath(
                        path = greenTrail,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFDCFCE7).copy(alpha = 0.6f),
                                Color(0xFF86EFAC).copy(alpha = 0.42f),
                                Color(0xFFBBF7D0).copy(alpha = 0.22f)
                            )
                        )
                    )
                }

                // Lower Slogan + Dual Accent Brush Strokes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 24.dp)
                        .graphicsLayer {
                            alpha = taglineAlpha.value
                            translationY = taglineOffset.value
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.splash_made_in_india),
                        fontSize = sloganSize,
                        fontWeight = FontWeight.Bold,
                        color = SplashDeepGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.splash_made_for_india),
                        fontSize = sloganSize,
                        fontWeight = FontWeight.Bold,
                        color = SplashPrimaryGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Canvas(
                        modifier = Modifier
                            .width(204.dp)
                            .height(18.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val saffronStroke = Path().apply {
                            moveTo(0f, h * 0.74f)
                            quadraticTo(w * 0.46f, h * 0.06f, w * 0.90f, h * 0.16f)
                        }
                        drawPath(
                            path = saffronStroke,
                            brush = Brush.horizontalGradient(
                                listOf(SplashSaffronDeep, SplashSaffron)
                            ),
                            style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                        )
                        val greenStroke = Path().apply {
                            moveTo(w * 0.38f, h * 0.92f)
                            quadraticTo(w * 0.72f, h * 0.46f, w, h * 0.42f)
                        }
                        drawPath(
                            path = greenStroke,
                            brush = Brush.horizontalGradient(
                                listOf(SplashPrimaryGreen, SplashEmerald)
                            ),
                            style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                        )
                    }
                }

                // Bottom CTA + Auto-progress indicator + Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 28.dp, vertical = 4.dp)
                        .graphicsLayer { alpha = ctaAlpha.value },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = ::finishOnce,
                        enabled = isReady,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SplashPrimaryGreen,
                            contentColor = SplashWhite
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 1.dp
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .widthIn(min = 190.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = SplashPrimaryGreen.copy(alpha = 0.35f),
                                spotColor = SplashPrimaryGreen.copy(alpha = 0.35f)
                            )
                            .testTag("btn_splash_get_started")
                    ) {
                        Text(
                            text = stringResource(R.string.splash_get_started),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Slim auto-advance loading bar
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SplashMintSoft)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(autoProgress.value)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(SplashPrimaryGreen)
                        )
                    }

                    // Footer: — A Product by Cluay Techlabs —
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(SplashDivider)
                        )
                        Text(
                            text = stringResource(R.string.splash_footer),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = SplashFooter,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(SplashDivider)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingMathGlyph(
    symbol: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = symbol,
        fontSize = 36.sp,
        fontWeight = FontWeight.Light,
        color = SplashPrimaryGreen,
        modifier = modifier
    )
}
