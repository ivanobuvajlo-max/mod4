#version 330

uniform sampler2D InSampler;
uniform sampler2D HalfSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform KawaseConfig {
    float Offset;
};

// Dual Kawase upsample: четыре кардинальных выборки с весом 2 и четыре диагонали с весом 1, всего /12.
// Результат складывается с уровнем того же размера из пирамиды спуска (HalfSampler).
void main() {
    vec2 hp = Offset * 0.5 / vec2(textureSize(InSampler, 0));
    vec3 sum = vec3(0.0);
    sum += texture(InSampler, texCoord + vec2(-2.0 * hp.x, 0.0)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2( 2.0 * hp.x, 0.0)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0, -2.0 * hp.y)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0,  2.0 * hp.y)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(-hp.x, -hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( hp.x, -hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2(-hp.x,  hp.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( hp.x,  hp.y)).rgb;
    vec3 down = texture(HalfSampler, texCoord).rgb;
    fragColor = vec4(sum / 12.0 + down, 1.0);
}
