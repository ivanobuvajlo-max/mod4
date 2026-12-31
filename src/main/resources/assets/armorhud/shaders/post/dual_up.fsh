#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform KawaseConfig {
    float Offset;
};

// Dual Kawase, вверх: восемь выборок, диагонали с двойным весом.
void main() {
    vec2 d = vec2(Offset) / InSize;
    vec3 sum = texture(InSampler, texCoord + vec2(-2.0 * d.x, 0.0)).rgb
             + texture(InSampler, texCoord + vec2( 2.0 * d.x, 0.0)).rgb
             + texture(InSampler, texCoord + vec2(0.0, -2.0 * d.y)).rgb
             + texture(InSampler, texCoord + vec2(0.0,  2.0 * d.y)).rgb;
    sum += (texture(InSampler, texCoord + vec2(-d.x, -d.y)).rgb
          + texture(InSampler, texCoord + vec2( d.x, -d.y)).rgb
          + texture(InSampler, texCoord + vec2(-d.x,  d.y)).rgb
          + texture(InSampler, texCoord + vec2( d.x,  d.y)).rgb) * 2.0;
    fragColor = vec4(sum / 12.0, 1.0);
}
