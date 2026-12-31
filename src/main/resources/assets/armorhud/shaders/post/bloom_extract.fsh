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
    // мягкое колено порога: квадратичный разгон вокруг Threshold, дальше линейно
    float knee = 0.04; // узкое колено: средние тона не размываются
    float soft = clamp(luma - Threshold + knee, 0.0, 2.0 * knee);
    soft = soft * soft / (4.0 * knee);
    float contrib = max(soft, luma - Threshold) / max(luma, 1e-4);
    fragColor = vec4(c * contrib, 1.0);
}
