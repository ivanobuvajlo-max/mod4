#version 330

uniform sampler2D InSampler;
uniform sampler2D FxSampler;
uniform sampler2D GlowSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform AddConfig {
    float Intensity;
};

// Чистое сложение: кадр берётся пиксель в пиксель, там где эффектов нет, он не меняется.
void main() {
    vec3 world = texture(InSampler, texCoord).rgb;
    vec3 sharp = texture(FxSampler, texCoord).rgb;
    vec3 glow = texture(GlowSampler, texCoord).rgb;
    fragColor = vec4(world + sharp + glow * Intensity, 1.0);
}
