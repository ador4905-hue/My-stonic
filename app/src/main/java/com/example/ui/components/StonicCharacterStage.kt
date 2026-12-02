package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CompanionActivityState
import com.example.ui.theme.LocalStonicColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * AGSL shader that applies a subtle, gentle wave ONLY to the outer flowing hair
 * while the character is speaking. The central face/head oval is strictly locked
 * to zero displacement, and when idle the character remains completely still.
 */
private const val HAIR_FLOW_SHADER_SRC = """
    uniform shader contents;
    uniform float2 resolution;
    uniform float time;
    uniform float intensity;

    half4 main(float2 fragCoord) {
        if (resolution.x <= 1.0 || resolution.y <= 1.0 || intensity <= 0.01) {
            return contents.eval(fragCoord);
        }
        float2 uv = fragCoord / resolution;

        // Protected central face oval: strictly zero displacement inside
        float2 faceCenter = float2(0.54, 0.34);
        float2 faceRadii = float2(0.12, 0.15);
        float faceDist = length((uv - faceCenter) / faceRadii);
        float hairMask = smoothstep(1.0, 1.9, faceDist);

        float edgeGuard = smoothstep(0.0, 0.08, uv.x) * smoothstep(1.0, 0.92, uv.x)
                        * smoothstep(0.0, 0.06, uv.y) * smoothstep(1.0, 0.92, uv.y);

        float waveX = sin(uv.y * 10.0 - time * 1.4) * 0.65
                    + sin(uv.y * 17.0 + uv.x * 4.0 - time * 1.8) * 0.35;
        float waveY = cos(uv.x * 8.0 + time * 1.1) * 0.30;

        float2 offset = float2(waveX, waveY) * intensity * hairMask * edgeGuard;
        return contents.eval(fragCoord + offset);
    }
"""

/**
 * Renders the exact preserved My Stonic character image in full (never cropped).
 * - Serene and still when idle
 * - Subtle, gentle hair & body micro-motion ONLY when speaking
 * - ZERO eye blinking, ZERO lip-sync, ZERO facial animation, ZERO star symbols
 */
@Composable
fun StonicCharacterStage(
    activityState: CompanionActivityState,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val stonicColors = LocalStonicColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "stonic_motion")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath_phase"
    )

    val hairTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hair_time"
    )

    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    // Move gently ONLY when speaking; remain serene and still otherwise
    val isSpeaking = activityState == CompanionActivityState.SPEAKING

    val motionWeight by animateFloatAsState(
        targetValue = if (isSpeaking) 1f else 0f,
        animationSpec = spring(stiffness = 120f),
        label = "speaking_motion_weight"
    )

    val smoothHairIntensity by animateFloatAsState(
        targetValue = if (isSpeaking) 1.35f else 0f,
        animationSpec = spring(stiffness = 140f),
        label = "hair_intensity"
    )

    val bodyFloatY = sin(breathPhase) * 1.6f * motionWeight
    val bodyScale = 1f + (sin(breathPhase - 0.5f) * 0.004f * motionWeight)
    val bodySwayDeg = sin(breathPhase * 0.5f) * 0.22f * motionWeight

    val hairShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(HAIR_FLOW_SHADER_SRC) }.getOrNull()
        } else {
            null
        }
    }

    val stageShape = RoundedCornerShape(24.dp)

    BoxWithConstraints(
        modifier = modifier
            .clip(stageShape)
            .background(stonicColors.characterStageBg)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        stonicColors.characterRimGlow.copy(alpha = 0.42f),
                        stonicColors.characterRimGlow.copy(alpha = 0.10f)
                    )
                ),
                shape = stageShape
            ),
        contentAlignment = Alignment.Center
    ) {
        val auraAlpha = when (activityState) {
            CompanionActivityState.IDLE -> 0.14f
            CompanionActivityState.THINKING -> 0.20f + auraPulse * 0.12f
            CompanionActivityState.LISTENING -> 0.24f + rmsLevel * 0.28f
            CompanionActivityState.SPEAKING -> 0.24f + auraPulse * 0.18f
        }

        // Subtle circular aura ring behind character when listening/speaking (no star symbols)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val baseRadius = size.minDimension * 0.36f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        stonicColors.cyanPulse.copy(alpha = auraAlpha),
                        stonicColors.characterRimGlow.copy(alpha = auraAlpha * 0.30f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.4f
                ),
                radius = baseRadius * 1.4f,
                center = center
            )

            if (activityState == CompanionActivityState.LISTENING ||
                activityState == CompanionActivityState.SPEAKING
            ) {
                val ringScale = 0.90f + auraPulse * 0.18f + rmsLevel * 0.14f
                drawCircle(
                    color = stonicColors.cyanPulse.copy(alpha = auraAlpha * 0.55f),
                    radius = baseRadius * ringScale,
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.stonic_character),
            contentDescription = stringResource(R.string.character_cd),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .graphicsLayer {
                    translationY = bodyFloatY
                    scaleX = bodyScale
                    scaleY = bodyScale
                    rotationZ = bodySwayDeg
                    transformOrigin = TransformOrigin(0.5f, 0.85f)

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        hairShader != null &&
                        smoothHairIntensity > 0.01f &&
                        size.width > 1f &&
                        size.height > 1f
                    ) {
                        hairShader.setFloatUniform("resolution", size.width, size.height)
                        hairShader.setFloatUniform("time", hairTime)
                        hairShader.setFloatUniform("intensity", smoothHairIntensity)
                        renderEffect = RenderEffect
                            .createRuntimeShaderEffect(hairShader, "contents")
                            .asComposeRenderEffect()
                    } else {
                        renderEffect = null
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            stonicColors.characterStageBg.copy(alpha = 0.28f)
                        )
                    )
                )
        )
    }
}
