#version 150

in vec3 Position;
in vec4 Color;
uniform mat4 ProjMat;

void main() {
    gl_Position = ProjMat * vec4(Position, Color.a);
}
