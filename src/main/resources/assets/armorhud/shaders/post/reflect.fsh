#version 330

// Вода и лужи с отражениями (screen-space): рябь привязана к миру, френель, блики, капли дождя.
uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform ReflectConfig {
    vec4 Lens; // tan(fovX/2), tan(fovY/2), pitch, yaw
    vec4 Eye;  // позиция камеры xyz, время в секундах
    vec4 Opt;  // режим (1 лужи, 2 вода, 3 глянец), сила, волны, дождь
};

const float NEAR = 0.05;
const int STEPS = 56;

float linearZ(vec2 uv) { return NEAR / max(1.0 - texture(DepthSampler, uv).r, 1e-7); }
bool isSky(vec2 uv) { return texture(DepthSampler, uv).r >= 0.99999; }

vec3 viewPos(vec2 uv) {
    float z = linearZ(uv);
    vec2 n = uv * 2.0 - 1.0;
    return vec3(n * Lens.xy * z, z);
}

vec2 project(vec3 p) { return p.xy / (p.z * Lens.xy) * 0.5 + 0.5; }
bool inside(vec2 uv) { return all(greaterThan(uv, vec2(0.0))) && all(lessThan(uv, vec2(1.0))); }

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Высота волн: три слоя, каждый плывёт в свою сторону.
float height(vec2 p, float t) {
    return noise(p * 0.9 + vec2(t * 0.35, t * 0.18)) * 0.55
         + noise(p * 2.3 + vec2(-t * 0.42, t * 0.51)) * 0.30
         + noise(p * 5.7 + vec2(t * 0.90, -t * 0.73)) * 0.15;
}

// Круги от капель: по одной капле на клетку.
vec2 drops(vec2 p, float t) {
    vec2 sum = vec2(0.0);
    vec2 cell = floor(p * 1.6);
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            vec2 c = cell + vec2(float(x), float(y));
            float phase = fract(t * 0.9 + hash(c));
            vec2 d = p * 1.6 - c - vec2(hash(c + 7.1), hash(c + 3.7));
            float len = length(d);
            float wave = sin((len - phase * 1.2) * 28.0)
                * smoothstep(0.18, 0.0, abs(len - phase * 1.2)) * (1.0 - phase);
            sum += d / max(len, 1e-3) * wave;
        }
    }
    return sum;
}

void main() {
    vec3 base = texture(InSampler, texCoord).rgb;
    fragColor = vec4(base, 1.0);
    if (Opt.x < 0.5 || isSky(texCoord)) return;

    vec3 P = viewPos(texCoord);
    if (P.z > 64.0) return;

    // Оси камеры в мире.
    float sp = sin(Lens.z), cp = cos(Lens.z), sy = sin(Lens.w), cy = cos(Lens.w);
    vec3 forward = vec3(-sy * cp, -sp, cy * cp);
    vec3 right = vec3(-cy, 0.0, -sy);
    vec3 upAxis = cross(right, forward);
    mat3 toWorld = mat3(right, upAxis, forward);
    mat3 toView = transpose(toWorld);
    vec3 worldUp = toView * vec3(0.0, 1.0, 0.0);

    vec2 texel = 1.0 / vec2(textureSize(DepthSampler, 0));
    vec3 r = viewPos(texCoord + vec2(texel.x, 0.0)) - P;
    vec3 l = P - viewPos(texCoord - vec2(texel.x, 0.0));
    vec3 u = viewPos(texCoord + vec2(0.0, texel.y)) - P;
    vec3 b = P - viewPos(texCoord - vec2(0.0, texel.y));
    vec3 dx = abs(r.z) < abs(l.z) ? r : l;
    vec3 dy = abs(u.z) < abs(b.z) ? u : b;
    vec3 N = normalize(cross(dx, dy));
    if (dot(N, P) > 0.0) N = -N;
    float flatness = smoothstep(0.90, 0.98, dot(N, worldUp));
    if (flatness <= 0.0) return;

    vec3 world = Eye.xyz + toWorld * P;
    float t = Eye.w;

    // Где вода: везде или пятнами-лужами, привязанными к миру.
    float water = 1.0;
    if (Opt.x < 1.5) {
        float spots = noise(world.xz * 0.23) * 0.7 + noise(world.xz * 0.71) * 0.3;
        water = smoothstep(0.38 - abs(Opt.w) * 0.12, 0.48 - abs(Opt.w) * 0.12, spots);
    }

    // Наклон поверхности от волн; вдали волны гасим, чтобы не рябило.
    // Глянец и сухие участки — ровное зеркало: волны и капли там не считаем вовсе.
    bool gloss = Opt.x > 2.5;
    vec2 slope = vec2(0.0);
    if (!gloss && water > 0.0) {
        float e = 0.06;
        float h0 = height(world.xz, t);
        slope = vec2(height(world.xz + vec2(e, 0.0), t) - h0,
                     height(world.xz + vec2(0.0, e), t) - h0) / e;
        float calm = 1.0 / (1.0 + P.z * 0.09);
        slope *= Opt.z * calm * (Opt.x < 1.5 ? 0.035 : 0.085);
        if (abs(Opt.w) > 0.01 && P.z < 24.0) slope += drops(world.xz, t) * 0.09 * abs(Opt.w) * calm;
        slope *= water;
    }
    vec3 n = toView * normalize(vec3(-slope.x, 1.0, -slope.y));

    vec3 V = normalize(P);
    vec3 dir = reflect(V, n);
    float lift = dot(dir, worldUp);
    if (lift < 0.02) dir = normalize(dir + worldUp * (0.02 - lift));

    vec3 origin = P + worldUp * (0.015 + P.z * 0.003);
    float travelled = 0.0;
    float stepLen = (0.075 + P.z * 0.0105);
    vec2 hit = vec2(-1.0);
    for (int i = 0; i < STEPS; i++) {
        float prev = travelled;
        travelled += stepLen;
        stepLen *= 1.085;
        vec3 q = origin + dir * travelled;
        if (q.z <= NEAR) break;
        vec2 uv = project(q);
        if (!inside(uv)) break;
        float behind = q.z - linearZ(uv);
        if (behind > 0.0 && behind < max(0.45, stepLen * 1.4)) {
            float lo = prev, hi = travelled;
            for (int j = 0; j < 6; j++) {
                float mid = (lo + hi) * 0.5;
                vec3 m = origin + dir * mid;
                if (m.z > linearZ(project(m))) hi = mid; else lo = mid;
            }
            hit = project(origin + dir * hi);
            travelled = hi;
            break;
        }
    }

    vec3 refl = vec3(0.0);
    float cover = 0.0; // насколько найденное отражение закрывает небо
    if (hit.x >= 0.0) {
        vec2 blur = texel * clamp(travelled * 0.22, 0.4, 3.0);
        vec3 c = texture(InSampler, hit).rgb * 0.4;
        c += texture(InSampler, hit + vec2(blur.x, blur.y * 2.0)).rgb * 0.15;
        c += texture(InSampler, hit + vec2(-blur.x, blur.y * 2.0)).rgb * 0.15;
        c += texture(InSampler, hit + vec2(blur.x, -blur.y * 2.0)).rgb * 0.15;
        c += texture(InSampler, hit + vec2(-blur.x, -blur.y * 2.0)).rgb * 0.15;
        vec2 edge = smoothstep(vec2(0.0), vec2(0.09), hit) * (1.0 - smoothstep(vec2(0.91), vec2(1.0), hit));
        cover = edge.x * edge.y;
        refl = c;
    }
    // Небо как запасной вариант: выборки только там, где отражение его не закрывает.
    if (cover < 1.0) {
        vec2 skyUv = dir.z > 0.05 ? project(dir * 1000.0) : vec2(texCoord.x, 0.99);
        skyUv = clamp(skyUv, vec2(0.01), vec2(0.99));
        vec3 sky = Opt.w >= 0.0 && isSky(skyUv) ? texture(InSampler, skyUv).rgb : base * 0.62;
        refl = mix(sky, refl, cover);
    }
    // Глянец: блок остаётся своим, отражение лежит поверх него, без воды и подкраски.
    if (gloss) {
        float c0 = clamp(dot(-V, n), 0.0, 1.0);
        float shine = 0.26 + 0.50 * pow(1.0 - c0, 3.0);
        float amount = shine * Opt.y * flatness * (1.0 - smoothstep(44.0, 64.0, P.z));
        if (hit.x < 0.0) amount *= 0.55; // пустое небо отражается слабее предметов
        // Неровности самой текстуры: светлые пиксели блока блестят чуть сильнее.
        float grain = dot(base, vec3(0.2126, 0.7152, 0.0722));
        amount *= 0.80 + 0.60 * grain;
        float glow = max(dot(refl, vec3(0.2126, 0.7152, 0.0722)) - 0.55, 0.0);
        vec3 color = mix(base * 0.90, refl, clamp(amount, 0.0, 0.62));
        color += refl * glow * amount * 0.9; // фонари и солнце горят в полу
        fragColor = vec4(color, 1.0);
        return;
    }

    // Яркие предметы (фонари, солнце) дают блики на волнах.
    float lum = dot(refl, vec3(0.2126, 0.7152, 0.0722));
    refl *= 1.0 + smoothstep(0.62, 1.0, lum) * 0.35;

    float cosine = clamp(dot(-V, n), 0.0, 1.0);
    float fresnel = 0.16 + 0.84 * pow(1.0 - cosine, 3.0);
    vec2 screenEdge = smoothstep(vec2(0.0), vec2(0.075), texCoord) * (1.0 - smoothstep(vec2(0.925), vec2(1.0), texCoord));
    float edgeFade = screenEdge.x * screenEdge.y;
    float fade = (1.0 - smoothstep(44.0, 64.0, P.z)) * flatness * edgeFade;
    float k = clamp((0.30 + fresnel) * Opt.y, 0.0, 0.94) * water * fade;
    if (Opt.x < 1.5) k += (1.0 - water) * fresnel * 0.20 * Opt.y * fade; // влажный блеск вне луж

    vec3 under = base * mix(1.0, Opt.x < 1.5 ? 0.62 : 0.55, water * fade);
    if (Opt.x > 1.5) under = mix(under, vec3(0.04, 0.16, 0.24), 0.38 * fade); // глубина воды
    fragColor = vec4(mix(under, refl, k), 1.0);
}
