#version 150

in vec3 skyRay;
out vec4 fragColor;
uniform float Phase;
uniform float Ruin;
uniform vec3 Look;

const float TAU = 6.28318530718;

vec3 spectrum(float t) {
    return 0.55 + 0.45 * cos(TAU * (t + vec3(0.0, -0.333333, 0.333333)));
}

float bell(float x) {
    return exp(-x * x);
}

// 以天球上的小圆绘制两道彩虹。色带宽度是角距离，不随视场角改变。
vec3 rainbow(vec3 sky, vec3 ray, vec3 axis, float time) {
    float drift = 0.013 * sin(time + 3.0 * ray.x) + 0.006 * sin(2.0 * time + 5.0 * ray.z);
    float d = dot(ray, axis) - 0.69 + drift;
    float visibility = smoothstep(0.0, 0.18, ray.y);
    float arc = bell(d * 32.0);
    float echo = bell((d + 0.085) * 49.0);
    vec3 color = spectrum(clamp(0.37 + d * 10.0, 0.0, 0.76));
    vec3 second = spectrum(clamp(0.37 - (d + 0.085) * 14.0, 0.0, 0.76));
    sky = mix(sky, color, arc * 0.33 * visibility);
    sky = mix(sky, second, echo * 0.16 * visibility);
    return sky + visibility * (0.12 * arc + 0.052 * bell(d * 10.0));
}

// 喷流沿天球大圆贯穿两侧地平线。横向角距决定宽度，纵向角距控制向外流动的光脉冲。
vec3 jets(vec3 sky, vec2 axis, float facing, float elevation, float time) {
    float across = abs(axis.x);
    if (elevation <= 0.0 || across > 0.65) return sky;
    float distanceAlong = abs(atan(axis.y, facing));
    float fade = smoothstep(0.0, 0.065, elevation) * smoothstep(0.022, 0.064, distanceAlong);
    float width = 0.010 + 0.026 * smoothstep(0.0, 0.8, distanceAlong);
    float d = across / width;
    float flow = 46.0 * distanceAlong - time * 14.0;
    if (Ruin > 0.5) {
        vec3 violet = vec3(0.46, 0.095, 0.83);
        return sky + fade * (violet * (0.28 + 0.10 * sin(flow)) * bell(d / 3.4)
                + violet * 0.69 * bell(d) + vec3(0.51, 0.34, 0.61) * bell(d / 0.23));
    }
    float hue = 1.24 * distanceAlong - Phase * 3.0 + 0.18 * sign(axis.y);
    vec3 jet = spectrum(hue);
    vec3 halo = spectrum(hue + 1.7 * axis.x + 0.09 * sin(flow * 0.5));
    float scatter = fade * bell(across / (0.085 + width * 2.8));
    sky = mix(sky, halo, scatter * (0.26 + 0.06 * sin(flow)));
    sky += scatter * halo * 0.17;
    sky = mix(sky, jet, 0.72 * fade * bell(d / 1.55));
    sky += fade * ((0.16 + 0.05 * sin(flow)) * halo * bell(d / 3.0)
            + (0.08 + 0.32 * jet) * bell(d) + vec3(0.68) * bell(d / 0.22));
    return sky;
}

// 用连续的天球方向扰动水平雾环，避免方位角在正北拼接出断面。
vec3 ruinSky(vec3 ray, float time) {
    vec3 sky = mix(vec3(0.235, 0.091, 0.355), vec3(0.036, 0.009, 0.095),
            smoothstep(0.0, 0.84, ray.y));
    float wave = sin(9.0 * ray.x + time) + sin(14.0 * ray.z - time * 2.0);
    float mist = sin(27.0 * ray.x + wave * 2.0 + time) * sin(19.0 * ray.z - 2.0 * time);
    float h = ray.y - 0.19 - wave * 0.022 - mist * 0.012;
    float belt = bell(h * 9.0) * (0.53 + 0.095 * wave + 0.14 * mist);
    belt += bell((h + 0.052 + 0.022 * mist) * 25.0) * 0.18;
    return sky + vec3(0.42, 0.115, 0.62) * belt * smoothstep(0.0, 0.10, ray.y);
}

// 暗色裂隙包裹一枚菱形光核。光棱沿吸积盘伸展，只有核心随视角偏转。
vec3 horizonEye(vec3 sky, vec2 p, vec2 gaze, float time) {
    vec2 q = p / 0.115;
    float slit = abs(q.y) + 0.41 * abs(q.x);
    if (slit > 1.12) return sky;
    float pulse = 0.91 + 0.09 * sin(time * 6.0);
    vec3 violet = vec3(0.45, 0.12, 1.0);
    vec3 pale = vec3(0.88, 0.81, 1.0);
    vec2 core = q - gaze * vec2(0.24, 0.095);
    float diamond = abs(core.x) + abs(core.y) * 0.78;
    float edge = slit - 0.41;
    sky = mix(sky, vec3(0.013, 0.004, 0.045), 1.0 - smoothstep(0.0, 0.095, edge));
    sky += violet * (0.44 * bell(edge * 42.0) + 0.18 * bell(edge * 10.0));
    // 只用视线偏移弯折光棱，避免中心线上纵坐标相减后整条喷流过曝。
    float ridge = abs(q.y - gaze.y * 0.095 * bell(core.x * 1.6));
    float taper = 1.0 - smoothstep(0.18, 2.20, abs(core.x));
    sky += violet * pulse * (0.68 * bell(diamond * 3.8) + 0.74 * bell(ridge * 15.0) * taper);
    sky += pale * pulse * bell(ridge / (0.005 + 0.019 * taper)) * taper * 1.35;
    sky += pulse * violet * (bell((diamond - 0.18) * 48.0) + 0.23 * bell((diamond - 0.26) * 66.0));
    sky = mix(sky, pale * pulse, 1.0 - smoothstep(0.105, 0.14, diamond));
    return mix(vec3(0.018, 0.002, 0.055), sky, smoothstep(0.044, 0.061, diamond));
}

vec3 quasar(vec3 sky, vec3 ray, float time) {
    vec3 center = normalize(vec3(0.29, 0.76, 1.0));
    float facing = dot(ray, center);
    vec3 east = normalize(cross(vec3(0.0, 1.0, 0.0), center));
    vec3 north = cross(center, east);
    vec2 axis = mat2(0.94, -0.342, 0.342, 0.94) * vec2(dot(ray, east), dot(ray, north));
    sky = jets(sky, axis, facing, ray.y, time);
    // 只有近核心的吸积盘使用切平面，喷流越过天顶后仍可见。
    if (facing < 0.56) return sky;
    vec2 p = axis / facing;
    float r = length(p);
    float pulse = sin(4.0 * time);
    vec2 disk = vec2(p.x, p.y * 4.6);
    float radius = length(disk);
    float spiral = atan(disk.y, disk.x + 0.00001) * 3.0 + radius * 70.0 - time * 5.0;
    float bands = 0.65 + 0.21 * sin(spiral) + 0.14 * sin(spiral * 2.0 + radius * 36.0);
    float ring = bell((radius - 0.19) * 7.4) * bands;
    if (Ruin > 0.5) {
        sky += vec3(0.21, 0.024, 0.39) * bell(r * 3.8);
        sky += vec3(0.61, 0.18, 0.89) * ring + vec3(0.54, 0.32, 0.73) * bell((radius - 0.24) * 82.0);
        vec2 gaze = mat2(0.94, -0.342, 0.342, 0.94) * vec2(dot(Look, east), dot(Look, north));
        return horizonEye(sky, p, gaze, time);
    }
    vec3 glow = spectrum(0.6 + 0.16 * sin(time) + 1.2 * r);
    sky += (0.12 + 0.14 * glow) * bell(r * 3.8);
    vec3 plasma = spectrum(radius * 2.65 + Phase + 0.09 * sin(spiral));
    sky = mix(sky, plasma, 0.94 * ring);
    sky += (0.14 + 0.24 * plasma) * ring + 0.30 * bell((radius - 0.24) * 82.0);
    sky = mix(sky, vec3(0.22, 0.10, 0.45), 0.8 * bell(r * 13.0));
    sky += vec3(1.0, 0.83, 0.62) * bell(r * 30.0) * (0.91 + 0.05 * pulse);
    return mix(sky, vec3(1.0, 0.99, 0.96), 1.0 - smoothstep(0.012, 0.024, r));
}

void main() {
    vec3 ray = normalize(skyRay);
    float time = TAU * Phase;
    if (Ruin > 0.5) {
        fragColor = vec4(quasar(ruinSky(ray, time), ray, time), 1.0);
        return;
    }
    vec3 horizon = vec3(0.71, 0.906, 0.98);
    vec3 sky = mix(horizon, vec3(0.18, 0.38, 0.82), pow(max(0.0, ray.y), 0.72));
    sky += vec3(0.11, 0.01, 0.04) * smoothstep(0.3, 1.0, ray.y);
    sky = rainbow(sky, ray, normalize(vec3(-0.63, -0.09, 0.78)), time);
    sky = rainbow(sky, ray, normalize(vec3(0.36, -0.17, -0.93)), time + 2.0);
    fragColor = vec4(quasar(sky, ray, time), 1.0);
}
