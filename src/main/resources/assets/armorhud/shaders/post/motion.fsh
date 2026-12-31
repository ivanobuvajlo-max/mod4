#version 330

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform MotionConfig {
    float Keep;
};

void main() {
    vec3 now = texture(InSampler, texCoord).rgb;
    vec3 prev = texture(PrevSampler, texCoord).rgb;
    fragColor = vec4(mix(now, prev, Keep), 1.0);
}
