#version 150

in vec3 Position;
uniform mat4 InverseSky;
out vec3 skyRay;

void main() {
    // 同一像素在两个深度处的反投影之差。用齐次坐标消去平移，避免远裁面除以零。
    vec4 nearPoint = InverseSky * vec4(Position.xy, -1.0, 1.0);
    vec4 farPoint = InverseSky * vec4(Position.xy, 1.0, 1.0);
    skyRay = farPoint.xyz * nearPoint.w - nearPoint.xyz * farPoint.w;
    gl_Position = vec4(Position.xy, 0.9999, 1.0);
}
