#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 Direction;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 center = texture(DiffuseSampler, texCoord).rgb * 0.227027;
    vec3 nearPair = texture(DiffuseSampler, texCoord + Direction * 1.384615).rgb
        + texture(DiffuseSampler, texCoord - Direction * 1.384615).rgb;
    vec3 farPair = texture(DiffuseSampler, texCoord + Direction * 3.230769).rgb
        + texture(DiffuseSampler, texCoord - Direction * 3.230769).rgb;
    fragColor = vec4(center + nearPair * 0.316216 + farPair * 0.070270, 1.0);
}
