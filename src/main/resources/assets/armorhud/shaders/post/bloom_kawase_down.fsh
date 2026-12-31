#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform KawaseConfig {
    float Offset;
};

// Dual Kawase downsample: центр с весом 4 и четыре диагонали с весом 1, всего /8.
void main() {
    vec2 hp = Offset * 0.5 / vec2(textureSize(InSampler, 0));
    vec3 sum = texture(InSampler, texCoord).rgb * 4.0;
    sum += texture(InSampler, texCoord + vec2(-hp.x, -hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( hp.x, -hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2(-hp.x,  hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( hp.x,  hp.y)).rgb;
    fragColor = vec4(sum / 8.0, 1.0);
}
