#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

// Dual Kawase, вниз: из полного кадра в 1/4. Пять bilinear-выборок накрывают 4x4 пикселя.
void main() {
    vec2 d = 1.0 / InSize;
    vec3 sum = texture(InSampler, texCoord).rgb * 4.0;
    sum += texture(InSampler, texCoord + vec2(-d.x, -d.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( d.x, -d.y)).rgb;
    sum += texture(InSampler, texCoord + vec2(-d.x,  d.y)).rgb;
    sum += texture(InSampler, texCoord + vec2( d.x,  d.y)).rgb;
    fragColor = vec4(sum * 0.125, 1.0);
}
