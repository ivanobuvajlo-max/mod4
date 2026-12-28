#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BlurConfig {
    vec2 Step;
};

void main() {
    float w[5] = float[](0.227027, 0.194594, 0.121621, 0.054054, 0.016216);
    vec2 d = Step / InSize;
    vec3 sum = texture(InSampler, texCoord).rgb * w[0];
    for (int i = 1; i < 5; i++) {
        sum += texture(InSampler, texCoord + d * float(i)).rgb * w[i];
        sum += texture(InSampler, texCoord - d * float(i)).rgb * w[i];
    }
    fragColor = vec4(sum, 1.0);
}
