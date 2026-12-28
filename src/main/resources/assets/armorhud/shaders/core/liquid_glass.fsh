#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;    // 0..1 внутри панели
in vec4 vertexColor;  // r = радиус в пикселях / 255, g = подсветка, b = непрозрачность

out vec4 fragColor;

float roundBox(vec2 p, vec2 half_, float r) {
    vec2 q = abs(p) - half_ + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

vec3 blurred(vec2 uv, vec2 px, float radius) {
    vec3 sum = texture(Sampler0, uv).rgb;
    float total = 1.0;
    for (int i = 1; i <= 28; i++) {
        float f = float(i) / 28.0;
        float a = float(i) * 2.39996323; // золотой угол: ровное пятно без полос
        float w = 1.0 - 0.6 * f;
        sum += texture(Sampler0, uv + vec2(cos(a), sin(a)) * sqrt(f) * radius * px).rgb * w;
        total += w;
    }
    return sum / total;
}

void main() {
    // Размер панели в пикселях узнаём из скорости изменения координат.
    vec2 size = 1.0 / max(vec2(length(vec2(dFdx(texCoord0.x), dFdy(texCoord0.x))),
                               length(vec2(dFdx(texCoord0.y), dFdy(texCoord0.y)))), vec2(1e-6));
    vec2 p = (texCoord0 - 0.5) * size;
    vec2 half_ = size * 0.5;
    float r = min(vertexColor.r * 255.0, min(half_.x, half_.y));
    float d = roundBox(p, half_, r);
    float cover = 1.0 - smoothstep(-1.0, 0.5, d);
    if (cover <= 0.0) {
        discard;
    }

    vec2 e = vec2(1.0, 0.0);
    vec2 n = normalize(vec2(roundBox(p + e.xy, half_, r) - roundBox(p - e.xy, half_, r),
                            roundBox(p + e.yx, half_, r) - roundBox(p - e.yx, half_, r)) + vec2(1e-6));

    // Фаска: у края стекло изгибает картинку как линза.
    float bezel = clamp(min(half_.x, half_.y) * 0.75, 6.0, 40.0);
    float t = 1.0 - clamp(-d / bezel, 0.0, 1.0);
    float bend = t * t * t * bezel * 1.7;

    vec2 px = 1.0 / vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy * px;
    vec2 shift = vec2(-n.x, n.y) * bend * px; // у экрана ось Y направлена вверх
    float blur = mix(11.0, 3.0, t);

    vec3 col = blurred(uv + shift, px, blur);
    if (t > 0.05) { // радужная кайма: красный и синий преломляются по-разному
        col.r = mix(col.r, blurred(uv + shift * 1.18, px, blur).r, t);
        col.b = mix(col.b, blurred(uv + shift * 0.82, px, blur).b, t);
    }

    float grey = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(grey), col, 1.3);
    col = mix(col, vec3(0.93, 0.95, 0.99), 0.24); // молочно-белое стекло; текст читается за счёт тени
    col += vertexColor.g * 0.07;

    // Блик по кромке: ярче сверху слева и снизу справа.
    float rim = smoothstep(-2.5, -0.5, d);
    float facing = abs(dot(n, normalize(vec2(-0.6, -0.8))));
    col += rim * (0.15 + 0.65 * facing * facing);
    col += t * t * 0.06;

    fragColor = vec4(col, cover * vertexColor.b) * ColorModulator;
}
