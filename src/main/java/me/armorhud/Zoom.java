package me.armorhud;

/** Плавный зум: множитель постепенно приближается к цели. */
public class Zoom {
    private static float current = 1f;
    private static long lastTime = System.nanoTime();

    /** Множитель чувствительности мыши: чем сильнее приближение, тем медленнее обзор. */
    public static double sensitivity() {
        return 1.0 / Math.max(1f, current);
    }

    public static float apply(float fov) {
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - lastTime) / 1_000_000_000f);
        lastTime = now;

        float target = Extras.zooming ? Extras.zoomPower : 1f;
        if (Extras.smoothZoom) {
            // Скорость не зависит от FPS.
            current += (target - current) * (1f - (float) Math.exp(-9f * seconds));
        } else {
            current = target;
        }
        return fov / current;
    }

    /** Колесо мыши во время зума меняет его силу. */
    public static void scroll(double amount) {
        if (amount != 0) {
            int step = amount > 0 ? 1 : -1;
            Extras.zoomPower = Math.max(2, Math.min(10, Extras.zoomPower + step));
        }
    }
}
