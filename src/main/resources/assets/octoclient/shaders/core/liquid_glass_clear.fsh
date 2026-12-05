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

// Frosted body: two-ring disc blur over the backdrop copy, radius in window
// pixels. The clear card frosts a little less than the shell so the scene
// still reads through it.
vec3 blurredBackdrop(vec2 uv, float radiusPx) {
    vec2 disc = vec2(radiusPx) / ScreenSize;
    vec3 acc = texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0))).rgb * 0.18;
    for (int i = 0; i < 6; i++) {
        float a = float(i) * 1.0471976;
        vec2 off = vec2(cos(a), sin(a)) * disc * 0.42;
        acc += texture(Sampler0, clamp(uv + off, vec2(0.0), vec2(1.0))).rgb * 0.10;
    }
    for (int i = 0; i < 10; i++) {
        float a = float(i) * 2.3999632;
        vec2 off = vec2(cos(a), sin(a)) * disc * 0.9;
        acc += texture(Sampler0, clamp(uv + off, vec2(0.0), vec2(1.0))).rgb * 0.024;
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
    float borderWidth = max(1.0, fwidth(dist) * 1.6);

    if (shape <= 0.003) {
        discard;
    }

    vec2 screenUv = gl_FragCoord.xy / ScreenSize;

    float inner = clamp(-dist / max(radius * 1.7 + 5.0, 1.0), 0.0, 1.0);
    float lens = pow(1.0 - inner, 2.1);
    vec2 bend = -normal * lens * (1.9 + radius * 0.10) / ScreenSize;

    float blurPx = clamp(minSide * 0.060, 12.0, 72.0);
    vec3 refracted = blurredBackdrop(screenUv + bend, blurPx);

    // Clear-liquid body: the scene comes through almost unaltered. Only the
    // navy tint and the top-lit grade give the sheet a shape; the rim and the
    // refraction carry the glass reading, so it never becomes a grey plate.
    vec3 body = tint.rgb;
    vec3 color = mix(refracted, refracted * body, 0.34);
    color = mix(color, body, 0.34);
    // Only a whisper of the old grey lift: it used to wash the sheet out to a
    // near-white plate, which read as milky instead of clear glass.
    color = mix(color, vec3(0.58, 0.64, 0.72), 0.02);
    color *= mix(1.01, 0.84, localCoord.y);
    color += vec3(0.030, 0.038, 0.050) * smoothstep(0.30, 0.0, localCoord.y);
    // A clear sheet darkens the scene a touch, it never brightens it.
    color *= 0.93;
    float sceneLum = dot(refracted, vec3(0.2126, 0.7152, 0.0722));
    color *= mix(1.0, 0.74, smoothstep(0.28, 0.84, sceneLum));

    // Polyglass is a tinted sheet, not white glass. Over a bright sky the sheet
    // used to flatten into a near-white plate, which read as milky and swallowed
    // the panel's light ink. The brighter the scene, the more the body pulls the
    // sheet toward its own tint; dark scenes stay almost clear.
    float sceneBright = smoothstep(0.22, 0.80, sceneLum);
    color = mix(color, body * 0.55, 0.60 * sceneBright);

    // Specular rim lit from the upper left.
    vec2 lightDir = normalize(vec2(-0.45, 0.89));
    float rim = clamp(1.0 - inner, 0.0, 1.0);
    float spec = pow(max(dot(normal, lightDir), 0.0), 2.0) * rim * rim * rim;
    color += vec3(1.0) * spec * (0.44 + panel.z * 0.32);

    float borderAlpha = clamp(tint.a, 0.0, 1.0);
    if (borderAlpha > 0.002) {
        float band = 1.0 - smoothstep(borderWidth - 0.75, borderWidth + 0.75, -dist);
        vec3 borderColor = mix(vec3(1.0), body, 0.26);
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
