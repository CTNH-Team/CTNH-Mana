#version 150

uniform sampler2D Sampler0;
uniform float Strength;
uniform float Ruin;
in vec2 screen;
out vec4 fragColor;

// Restrict the halo to bright violet highlights so white paving stays matte.
float violetLight(vec3 rgb) {
    return smoothstep(0.69, 0.92, rgb.b) * smoothstep(0.48, 0.71, rgb.r)
        * smoothstep(0.32, 0.55, rgb.b - rgb.g);
}

void main() {
    vec2 uv = screen * 0.5 + 0.5;
    vec4 scene = texture(Sampler0, uv);
    float gray = dot(scene.rgb, vec3(0.299, 0.587, 0.114));
    vec3 ash = vec3(gray * 0.94 + 0.045);
    vec3 violet = vec3(0.055, 0.012, 0.09) + gray * vec3(0.86, 0.56, 1.06);
    vec3 faded = mix(ash, violet, Ruin);
    if (Ruin > 0.5) {
        vec2 pixel = 1.0 / vec2(textureSize(Sampler0, 0));
        float glow = 0.0;
        for (int i = 0; i < 8; i++) {
            float angle = float(i) * 0.78539816;
            vec2 delta = vec2(cos(angle), sin(angle)) * pixel * (i % 2 == 0 ? 3.0 : 6.0);
            glow += violetLight(texture(Sampler0, uv + delta).rgb);
        }
        faded += vec3(0.58, 0.16, 0.85) * (violetLight(scene.rgb) + glow * 0.09);
    }
    fragColor = vec4(mix(scene.rgb, faded, Strength * 0.97), scene.a);
}
