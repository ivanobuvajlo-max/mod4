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
    vec3 glow = texture(BloomSampler, texCoord).rgb * Intensity;
    // мягкий тонмаппинг вместо жёсткого min(): яркие места не срезаются в плоское пятно
    glow = glow / (1.0 + glow);
    // screen-смешение: результат никогда не превышает 1, оттенки сохраняются
    fragColor = vec4(base.rgb + glow * (1.0 - base.rgb), 1.0);
}
