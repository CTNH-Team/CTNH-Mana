#version 150

in vec2 screen;
out vec4 fragColor;
uniform float Age;
uniform float Aperture;
uniform float Aspect;

// 各眼按屏幕比例定位，虹膜保持正圆，瞳孔向屏幕中心看。
vec4 watcher(vec2 center, float size, float delay) {
    vec2 p = (screen - center) * vec2(Aspect, 1.0) / (size * min(1.0, Aspect));
    if (abs(p.x) > 1.6 || abs(p.y) > 1.0 || Age < delay) return vec4(0.0);
    float openEye = smoothstep(delay, delay + 5.0, Age);
    float edge = abs(p.y) - 0.47 * (1.0 - p.x * p.x) * openEye;
    vec2 q = p + center * 0.28;
    float r = length(q);
    vec3 color = mix(vec3(0.96, 0.67, 1.0), vec3(0.54, 0.19, 0.86), smoothstep(0.25, 0.88, r));
    float iris = 1.0 - smoothstep(0.30, 0.34, r);
    color = mix(color, vec3(1.0, 0.30, 0.69) + vec3(0.0, 0.42, 0.08) * sin(r * 8.0), iris);
    color *= smoothstep(0.235, 0.268, length(q * vec2(3.5, 1.0)));
    color += vec3(0.98) * (1.0 - smoothstep(0.04, 0.065, length(q - vec2(-0.10, 0.12))));
    color = mix(color, vec3(0.035, 0.006, 0.07), smoothstep(-0.08, 0.0, edge));
    color += vec3(0.49, 0.10, 0.84) * exp(-18.0 * abs(edge - 0.03));
    return vec4(color, openEye * exp(-5.0 * max(0.0, edge - 0.045)));
}

void main() {
    if (Aperture <= 0.0) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    // 上下眼睑向中心夹紧，完全闭合后才显露新天空。
    float a = smoothstep(0.0, 1.0, Aperture);
    float edge = abs(screen.y) + 0.44 * screen.x * screen.x - 1.62 * a;
    float darkness = smoothstep(-0.055, 0.025, edge);
    vec4 eye = vec4(0.0);
    float veil = 0.0;
    if (Age < 32.0) {
        veil = (0.16 + 0.45 * smoothstep(0.25, 1.28, length(screen))) * smoothstep(0.0, 21.0, Age);
        eye += watcher(vec2(-0.56, 0.42), 0.28, 0.0);
        eye += watcher(vec2(0.52, -0.43), 0.31, 4.0);
        eye += watcher(vec2(0.62, 0.48), 0.23, 8.0);
        eye += watcher(vec2(-0.67, -0.31), 0.19, 11.0);
        eye += watcher(vec2(0.0, 0.18), 0.42, 15.0);
    }
    float alpha = mix(veil, 1.0, eye.a);
    vec3 rgb = mix(vec3(0.038, 0.004, 0.075) * veil, eye.rgb, eye.a);
    float opacity = mix(alpha, 1.0, darkness);
    fragColor = vec4(rgb * (1.0 - darkness) / max(opacity, 0.001), opacity);
}
