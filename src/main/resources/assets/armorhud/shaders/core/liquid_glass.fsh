#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;    // 0..1 внутри панели
in vec4 vertexColor;  // r = радиус в пикселях / 255, g = подсветка, b = непрозрачность, a = фаза бегущего блика

out vec4 fragColor;

float roundBox(vec2 p, vec2 half_, float r) {
    vec2 q = abs(p) - half_ + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

// Фон уже уменьшен в 4 раза и размыт двумя проходами Kawase.
// Здесь только мягкий апскейл: 5 выборок вместо прежних 32+64.
vec3 glass(vec2 uv, vec2 texel) {
    vec3 sum = texture(Sampler0, uv).rgb * 4.0;
    sum += texture(Sampler0, uv + vec2(-texel.x, -texel.y)).rgb;
    sum += texture(Sampler0, uv + vec2( texel.x, -texel.y)).rgb;
    sum += texture(Sampler0, uv + vec2(-texel.x,  texel.y)).rgb;
    sum += texture(Sampler0, uv + vec2( texel.x,  texel.y)).rgb;
    return sum * 0.125;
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

    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec2 px = texel * 0.25; // экранный пиксель в UV уменьшенного фона
    vec2 uv = gl_FragCoord.xy * px;
    vec2 shift = vec2(-n.x, n.y) * bend * px; // у экрана ось Y направлена вверх

    vec3 col = glass(uv + shift, texel);
    if (t > 0.05) { // радужная кайма: красный и синий преломляются по-разному
        col.r = mix(col.r, texture(Sampler0, uv + shift * 1.18).r, t);
        col.b = mix(col.b, texture(Sampler0, uv + shift * 0.82).b, t);
    }

    float grey = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(grey), col, 1.3);
    col = mix(col, vec3(0.93, 0.95, 0.99), 0.24); // молочно-белое стекло; текст читается за счёт тени
    col += vertexColor.g * 0.07;

    // лёгкий глянец сверху и внутренняя тень у нижней кромки — стекло кажется объёмным
    float sheen = 1.0 - texCoord0.y;
    col += sheen * sheen * 0.035;
    col *= 1.0 - 0.06 * smoothstep(-bezel, 0.0, d) * texCoord0.y;

    // Блик по кромке: ярче сверху слева и снизу справа, с мягким спадом.
    float rim = smoothstep(-3.0, -0.5, d);
    float facing = abs(dot(n, normalize(vec2(-0.6, -0.8))));
    col += rim * (0.15 + 0.65 * facing * facing);
    col += t * t * 0.06;

    // --- Отражения ---
    // 1. Кромка отражает то, что находится за пределами панели (выборка в обратную сторону).
    float fresnel = t * t;
    if (t > 0.0) { // в середине панели вес отражения равен нулю: выборки не делаем
        vec3 mirrored = glass(uv - shift * 2.4, texel);
        col = mix(col, mirrored * 1.12 + 0.10, fresnel * 0.42);
    }

    // 2. Две неподвижные косые полосы, как отражение окна на стекле.
    float diag = (texCoord0.x * size.x + texCoord0.y * size.y * 0.6) / (size.x + size.y * 0.6);
    float wide = (diag - 0.24) / 0.085;
    float thin = (diag - 0.40) / 0.022;
    float fall = 1.0 - 0.65 * texCoord0.y;
    col += (exp(-wide * wide) * 0.065 + exp(-thin * thin) * 0.055) * fall;

    // 3. Бегущий блик: проходит за первые 45% цикла, потом пауза.
    float run = vertexColor.a * 2.2;
    if (run < 1.0) {
        float glint = (diag - mix(-0.3, 1.3, smoothstep(0.0, 1.0, run))) / 0.07;
        col += exp(-glint * glint) * (0.10 + 0.55 * rim + 0.15 * fresnel);
    }

    // 4. Отражённый свет у нижней кромки берёт цвет фона под стеклом.
    float bounce = smoothstep(-bezel * 0.6, 0.0, d) * smoothstep(0.55, 1.0, texCoord0.y);
    if (bounce > 0.0) {
        col += glass(uv + vec2(0.0, 14.0 * px.y), texel) * bounce * 0.16;
    }

    fragColor = vec4(col, cover * vertexColor.b) * ColorModulator;
}
