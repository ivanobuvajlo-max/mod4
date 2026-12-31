#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform GlowConfig {
    vec2 Step;
};

void main() {
    vec2 d = Step / InSize;
    vec4 sum = vec4(0.0);
    float total = 0.0;
    for (int i = -6; i <= 6; i++) {
        float w = exp(-float(i * i) / 14.0);
        sum += texture(InSampler, texCoord + d * float(i)) * w;
        total += w;
    }
    fragColor = sum / total;
}
