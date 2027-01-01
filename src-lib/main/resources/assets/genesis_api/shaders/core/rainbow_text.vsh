#version 150 core

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out float v_Phase;

void main() {
    v_Phase = UV0.x;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}