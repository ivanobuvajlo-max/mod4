package me.armorhud;

/** Всё, что копится за время игры, чистится здесь: при смене мира и выходе с сервера. */
public final class WorldCache {
    private WorldCache() {
    }

    static void clear() {
        HudExtras.forgetWorld();
        DustField.forgetWorld();
        TargetMarker.forgetTarget();
        TargetCard.forgetTarget();
        Sight.clear();
        Txt.clear();
        MenuPaint.clearCache();
        Lines.clear();
        ProjectileTrail.clear();
        Trail.clear();
        Bubbles.clear();
        HitSparks.clear();
        ParticleGlow.clear();
        HitFx.clear();
        KillFx.clear();
        Cosmetics.clear();
        DamageNumbers.clear();
        Hitboxes.clear();
        Notifications.clearAll();
    }

    /** Выход с сервера: кэши и буферы видеокарты. Только из игрового потока. */
    public static void disconnect() {
        clear();
        release();
        Decor.resetTrail();
    }

    static void release() {
        Liquid.release();
        PostPool.release();
        DualBlur.release();
    }
}
