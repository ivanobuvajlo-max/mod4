package me.armorhud.render;

/** Общее время кадра и плавные движения, одинаковые при любом FPS. */
public final class AnimationEngine {
    private static long last = System.nanoTime();
    private static float delta = 1f / 60f;
    private static long frameId;

    private AnimationEngine() {
    }

    /** Вызывать один раз в начале кадра. После фриза шаг не больше 0.05 с. */
    public static float frame() {
        long now = System.nanoTime();
        delta = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        frameId++;
        return delta;
    }

    /** Номер кадра: чтобы считать движение один раз, даже если рисуют дважды. */
    public static long frameId() {
        return frameId;
    }

    public static float delta() {
        return delta;
    }

    public static float smooth(float current, float target, float speed, float dt) {
        return current + (target - current) * (1.0f - (float) Math.exp(-speed * dt));
    }

    public static float easeOutCubic(float t) {
        float u = 1f - clamp(t);
        return 1f - u * u * u;
    }

    public static float easeInOutQuad(float t) {
        float x = clamp(t);
        return x < 0.5f ? 2f * x * x : 1f - (-2f * x + 2f) * (-2f * x + 2f) / 2f;
    }

    private static float clamp(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    /** Пружина с мягким отскоком. */
    public static final class SpringValue {
        public float value;
        public float velocity;
        public float target;
        public float stiffness;
        public float damping;

        public SpringValue(float start, float target, float stiffness, float damping) {
            this.value = start;
            this.target = target;
            this.stiffness = stiffness;
            this.damping = damping;
        }

        public float update(float dt) {
            // Мелкие шаги: жёсткая пружина не разлетается при низком FPS.
            int steps = Math.max(1, (int) Math.ceil(dt / 0.008f));
            float h = dt / steps;
            for (int i = 0; i < steps; i++) {
                velocity += ((target - value) * stiffness - velocity * damping) * h;
                value += velocity * h;
            }
            return value;
        }
    }
}
