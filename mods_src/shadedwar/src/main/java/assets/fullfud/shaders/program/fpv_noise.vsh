#version 150

in vec4 Position;

uniform vec2 OutSize;

out vec2 texCoord;

void main() {
    // PostChain's projection is sized for the window. The FPV feed can be
    // smaller, so map its own target coordinates directly to the viewport.
    gl_Position = vec4(Position.xy / OutSize * 2.0 - 1.0, 0.2, 1.0);
    texCoord = Position.xy / OutSize;
}
