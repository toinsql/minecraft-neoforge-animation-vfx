#version 150

uniform sampler2D DiffuseSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 glow = texture(DiffuseSampler, texCoord).rgb;
    fragColor = vec4(glow * 1.45, 0.0);
}
