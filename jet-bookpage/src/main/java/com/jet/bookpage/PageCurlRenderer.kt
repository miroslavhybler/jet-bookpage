package com.jet.bookpage

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Bends this layer from its trailing edge towards its leading edge. The layer below stays live
 * and receives the translucent shadow emitted outside the projected paper.
 */
@Composable
internal fun Modifier.pageCurl(progress: () -> Float, tilt: () -> Float): Modifier {
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val program = remember { lazy { RuntimeShader(CurlShader) } }
    return graphicsLayer {
        val turn = progress().coerceIn(0f, 1f)
        alpha = if (turn == 1f) 0f else 1f
        if (turn == 0f || turn == 1f || size.isEmpty()) {
            renderEffect = null
        } else {
            val slope = tilt().coerceIn(-0.35f, 0.35f)
            val scale = 1f / sqrt(1f + slope * slope)
            val normalX = direction * scale
            val normalY = slope * scale
            val projectedWidth = size.width * normalX
            val projectedHeight = size.height * normalY
            val start = max(0f, projectedWidth) + max(0f, projectedHeight)
            val end = min(0f, projectedWidth) + min(0f, projectedHeight)
            val radius = 0.105f * size.minDimension * min(1f, 5f * min(turn, 1f - turn))
            val fold = start + (end - radius - start) * turn

            val shader = program.value
            shader.setFloatUniform("pageSize", size.width, size.height)
            shader.setFloatUniform("normal", normalX, normalY)
            shader.setFloatUniform("radius", max(0.01f, radius))
            shader.setFloatUniform("fold", fold)
            // A RenderEffect snapshots the uniforms. Reuse the compiled shader, then create
            // an effect with this frame's parameters. Android binds the subtree as its input.
            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, PageInput)
                .asComposeRenderEffect()
        }
    }
}

private const val PageInput = "page"

private const val CurlShader = """
uniform shader page;
uniform float2 pageSize;
uniform float2 normal;
uniform float radius;
uniform float fold;
const float PI = 3.14159265;

float edgeDistance(float2 uv) {
    float2 edges = min(uv, pageSize - uv);
    return min(edges.x, edges.y);
}

// For an unrolled material coordinate u, the cross-section is a straight sheet, then
// (r*sin(theta), r*(1-cos(theta))) around a cylinder, then a flat returning flap at z=2r.
float projectSheet(float u) {
    if (u < 0.0) return u;
    if (u > PI * radius) return PI * radius - u;
    return radius * sin(u / radius);
}

float castShadow(float2 p, float d) {
    // Intersect this cross-section with the original rectangular paper. This lets the shadow
    // follow the actual silhouette even near a lifted corner where the cylinder is incomplete.
    float2 across = float2(-p.x, pageSize.x - p.x) / normal.x;
    float nearEdge = min(across.x, across.y);
    float farEdge = max(across.x, across.y);
    if (abs(normal.y) > 0.0001) {
        float2 down = float2(-p.y, pageSize.y - p.y) / normal.y;
        nearEdge = max(nearEdge, min(down.x, down.y));
        farEdge = min(farEdge, max(down.x, down.y));
    }
    float crest = clamp(0.5 * PI * radius, d + nearEdge, d + farEdge);
    float gap = d - projectSheet(crest);
    float lift = 1.0 - cos(clamp(crest / radius, 0.0, PI));
    float softness = max(0.5, radius * 0.55 * lift);
    return 0.30 * min(1.0, lift) * exp(-max(0.0, gap) / softness);
}

half4 main(float2 p) {
    float d = dot(p, normal) - fold;
    float silhouette = clamp(radius - d + 0.5, 0.0, 1.0);
    if (silhouette == 0.0) return half4(0, 0, 0, castShadow(p, d));

    // Invert the cylinder projection. Both sides map to the same screen coordinate; the back
    // arc is closer to the viewer. Its decreasing projected x naturally mirrors the texture.
    float bend = clamp(d / radius, 0.0, 1.0);
    float angle = asin(bend);
    float frontU = d < 0.0 ? d : radius * angle;
    float backU = d < 0.0 ? PI * radius - d : radius * (PI - angle);
    float2 backUV = p + (backU - d) * normal;
    float backEdge = edgeDistance(backUV);
    float backCoverage = clamp(backEdge + 0.5, 0.0, 1.0);
    half4 paper = half4(0);
    if (backCoverage > 0.0) {
        paper = page.eval(clamp(backUV, float2(0.5), pageSize - 0.5));
        // Slightly veil the ink on the reverse. A broad highlight and a dark grazing edge
        // describe the changing surface normal between the flat flap and the tightest curl.
        float gloss = 1.0 - smoothstep(0.0, 0.50, abs(bend - 0.53));
        float light = 0.87 + 0.13 * gloss - 0.17 * smoothstep(0.72, 1.0, bend);
        paper.rgb = mix(paper.rgb, half3(0.86 * paper.a), 0.14) * half(light);
        paper *= half(backCoverage);
    }
    if (paper.a < 1.0) {
        float2 frontUV = p + (frontU - d) * normal;
        float frontCoverage = clamp(edgeDistance(frontUV) + 0.5, 0.0, 1.0);
        if (frontCoverage > 0.0) {
            half4 front = page.eval(clamp(frontUV, float2(0.5), pageSize - 0.5));
            float flapShadow = 0.16 * exp(-abs(backEdge) / max(0.5, radius * 0.35));
            front.rgb *= half(1.0 - 0.20 * bend * bend - flapShadow);
            paper += front * half(frontCoverage) * (1.0 - paper.a);
        }
    }
    paper *= half(silhouette);
    if (paper.a < 1.0) paper.a += half(castShadow(p, d)) * (1.0 - paper.a);
    return paper;
}
"""
