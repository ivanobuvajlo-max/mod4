#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform GradeConfig {
    vec4 Tint;
};

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    vec3 weights = vec3(0.299, 0.587, 0.114);
    vec3 balance = Tint.rgb / dot(Tint.rgb, weights);
    vec3 toned = color * mix(vec3(1.0), balance, Tint.a);
    // Тени чуть окрашиваются, чтобы серый не оставался серым.
    float shade = 1.0 - smoothstep(0.0, 0.6, dot(color, weights));
    toned += Tint.rgb * shade * Tint.a * 0.08;
    fragColor = vec4(clamp(toned, 0.0, 1.0), 1.0);
}
