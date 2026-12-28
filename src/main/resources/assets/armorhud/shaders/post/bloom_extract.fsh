#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform ExtractConfig {
    float Threshold;
};

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    fragColor = vec4(c * smoothstep(Threshold - 0.08, Threshold + 0.2, luma), 1.0);
}
