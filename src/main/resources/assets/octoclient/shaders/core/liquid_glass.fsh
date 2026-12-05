#version 330

#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 localCoord;
in vec4 tint;
in vec3 panel;

out vec4 fragColor;

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

// Frosted body: two-ring disc blur over the backdrop copy. The radius is
// given in window pixels so the frost keeps the same optical strength at
// every GUI scale. The wide outer ring is what makes the pane read as a
// thick liquid lens instead of a tinted rectangle.
vec3 blurredBackdrop(vec2 uv, float radiusPx) {
    vec2 disc = vec2(radiusPx) / ScreenSize;
    vec3 acc = texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0))).rgb * 0.14;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7853982;
        vec2 off = vec2(cos(a), sin(a)) * disc * 0.38;
        acc += texture(Sampler0, clamp(uv + off, vec2(0.0), vec2(1.0))).rgb * 0.072;
    }
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 2.3999632;
        vec2 off = vec2(cos(a), sin(a)) * disc * 0.82;
        acc += texture(Sampler0, clamp(uv + off, vec2(0.0), vec2(1.0))).rgb * 0.027;
    }
    return acc;
}

void main() {
    // Rebuild the panel geometry from the screen-space derivatives of UV0.
    // Every fragment of the quad shares the same panel, so this is exact.
    vec2 panelPx = vec2(
        1.0 / max(abs(dFdx(localCoord.x)), 1e-6),
        1.0 / max(abs(dFdy(localCoord.y)), 1e-6));
    float minSide = min(panelPx.x, panelPx.y);
    float radius = clamp(panel.x, 0.0, 0.5) * minSide;

    vec2 halfSize = max(panelPx * 0.5 - vec2(0.75), vec2(0.5));
    vec2 point = (localCoord - 0.5) * panelPx;
    float dist = sdRoundBox(point, halfSize, radius);

    // All derivatives are taken before the discard so neighbouring fragments
    // never see a divergent control flow.
    vec2 grad = vec2(dFdx(dist), dFdy(dist));
    vec2 normal = length(grad) > 1e-6 ? normalize(grad) : vec2(0.0, -1.0);
    float aa = max(fwidth(dist) * 1.15, 0.6);
    float shape = 1.0 - smoothstep(-aa, aa, dist);
    // Border width in physical pixels. Deriving it from the SDF keeps the line
    // exactly one pixel-ish wide and anti-aliased at every GUI scale, which a
    // rectangle fill in virtual coordinates can never be.
    float borderWidth = max(1.0, fwidth(dist) * 1.6);

    if (shape <= 0.003) {
        discard;
    }

    vec2 screenUv = gl_FragCoord.xy / ScreenSize;

    // Thickness profile of the sheet: thin at the rim, full in the middle.
    // Light is bent where the thickness gradient is steepest, which is what
    // rounds the corners into a wet lens edge.
    float inner = clamp(-dist / max(radius * 1.7 + 6.0, 1.0), 0.0, 1.0);
    float lens = pow(1.0 - inner, 2.1);
    vec2 bend = -normal * lens * (2.4 + radius * 0.14) / ScreenSize;

    // Frost radius scales with the sheet, so the 900 px window and a 150 px
    // chip frost to the same apparent softness.
    float blurPx = clamp(minSide * 0.095, 18.0, 108.0);
    vec3 refracted = blurredBackdrop(screenUv + bend, blurPx);

    // One smoked-navy material for every sheet, exactly the reference's body.
    // The blurred scene is pulled toward the glass tint, then grade-lit from
    // above; there is no white veil and no grey lift, so the pane can never
    // read as an opaque flat plate.
    vec3 body = tint.rgb;
    vec3 color = mix(refracted, refracted * body, 0.34);
    color = mix(color, body, 0.44);
    // Cool frosted slate-silver lift so the sheet reads as translucent frosted glass.
    color = mix(color, vec3(0.46, 0.52, 0.60), 0.07);
    color *= mix(1.10, 0.88, localCoord.y);
    // Soft light pooling under the top edge, as if the sheet were lit from
    // outside the window.
    color += vec3(0.055, 0.068, 0.088) * smoothstep(0.32, 0.0, localCoord.y);
    // A bright sky behind the sheet must not turn it into a pale plate: the
    // brighter the scene, the more the body closes up.
    float sceneLum = dot(refracted, vec3(0.2126, 0.7152, 0.0722));
    color *= mix(1.0, 0.72, smoothstep(0.24, 0.80, sceneLum));

    // Specular rim lit from the upper left. Kept subtle so cards have a clean
    // frosted edge without harsh white top/bottom stripes.
    vec2 lightDir = normalize(vec2(-0.45, 0.89));
    float rim = clamp(1.0 - inner, 0.0, 1.0);
    float spec = pow(max(dot(normal, lightDir), 0.0), 2.4) * rim * rim * rim;
    // panel.z < 0 is the "matte" flag: keep the rim but drop the glint.
    float specStrength = panel.z < -0.5 ? 0.0 : (0.14 + panel.z * 0.16);
    color += vec3(1.0) * spec * specStrength;
    // Corner glint: subtle highlight at the top-left corner of the sheet.
    float cornerLight = smoothstep(0.16, 0.0, localCoord.y) * smoothstep(0.20, 0.0, localCoord.x);
    color += vec3(0.95, 0.97, 1.0) * cornerLight * 0.035;

    // Border: tint.a carries its strength, so the rim comes from the same
    // signed distance field as the sheet and stays smooth at every scale.
    float borderAlpha = clamp(tint.a, 0.0, 1.0);
    if (borderAlpha > 0.002) {
        float band = 1.0 - smoothstep(borderWidth - 0.75, borderWidth + 0.75, -dist);
        vec3 borderColor = mix(vec3(1.0), body, 0.22);
        // Top-lit rim: the same hairline reads as light coming from above.
        borderColor *= mix(1.0, 0.86, smoothstep(0.15, 0.85, localCoord.y));
        color = mix(color, borderColor, band * borderAlpha);
    }

    float opacity = clamp(panel.y, 0.0, 1.0);

    // 8-bit targets band badly on these very dark gradients; a sub-LSB dither
    // removes the stepping without being visible.
    float dither = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
    color += dither / 255.0;

    fragColor = vec4(color, opacity * shape) * ColorModulator;
}
