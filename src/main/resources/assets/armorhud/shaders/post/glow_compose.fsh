#version 330

uniform sampler2D InSampler;
uniform sampler2D TightSampler;
uniform sampler2D WideSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform CompConfig {
    float Intensity;
};

void main() {
    vec4 mask = texture(InSampler, texCoord);
    vec4 tight = texture(TightSampler, texCoord);
    vec4 wide = texture(WideSampler, texCoord);
    vec3 white = vec3(1.0, 0.97, 0.93);
    if (mask.a > 0.5) {
        // Внутри силуэта: светлая заливка и почти белая кайма у края.
        float rim = clamp((1.0 - tight.a) * 2.2, 0.0, 1.0);
        vec3 fill = mix(mask.rgb, white, 0.35);
        fragColor = vec4(mix(fill, white, rim), clamp(mix(0.46, 0.96, rim) * Intensity, 0.0, 0.98));
        return;
    }
    // Снаружи: яркое ядро ореола, дальше мягкий цветной хвост.
    float a = clamp((tight.a * 1.7 + wide.a * 0.9) * Intensity, 0.0, 1.0);
    vec3 base = (tight.rgb + wide.rgb) / max(tight.a + wide.a, 0.0001);
    fragColor = vec4(mix(base, white, smoothstep(0.24, 0.5, tight.a)), a);
}
