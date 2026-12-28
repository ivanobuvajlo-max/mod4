#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

uniform sampler2D BloomSampler;

layout(std140) uniform MixConfig {
    float Intensity;
};

void main() {
    vec4 base = texture(InSampler, texCoord);
    vec3 glow = texture(BloomSampler, texCoord).rgb;
    fragColor = vec4(base.rgb + min(glow * Intensity, 1.0) * (1.0 - base.rgb * 0.85), 1.0);
}
