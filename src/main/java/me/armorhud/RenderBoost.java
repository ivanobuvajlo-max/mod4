package me.armorhud;

import me.armorhud.mixin.CameraAccessor;
import me.armorhud.render.CircleLut;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Ускорители рендера: блок-сущности, блики, частицы, огонь и вода. */
public final class RenderBoost {
    public static boolean blockEntities = false;
    public static int distance = 48; // блоков
    public static boolean noGlint = false;
    public static boolean noParticles = false;
    public static boolean simpleFire = false;

    private RenderBoost() {
    }

    /** true — блок-сущность можно не рисовать: далеко или за спиной камеры. */
    public static boolean skip(BlockEntity entity) {
        boolean hide = hidden(entity);
        if (hide) {
            Perf.countSkip();
        }
        return hide;
    }

    private static boolean hidden(BlockEntity entity) {
        if (!blockEntities && !Ultra.enabled) {
            return false;
        }
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        Vec3d eye = ((CameraAccessor) camera).armorhud$pos();
        BlockPos pos = entity.getPos();
        double dx = pos.getX() + 0.5 - eye.x, dy = pos.getY() + 0.5 - eye.y, dz = pos.getZ() + 0.5 - eye.z;
        if (dx * dx + dy * dy + dz * dz > (double) distance * distance) {
            return true;
        }
        if (entity instanceof BeaconBlockEntity) {
            return false; // луч высокий: он виден, даже когда сам маяк за спиной
        }
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double cp = CircleLut.cos(pitch);
        double ahead = -CircleLut.sin(yaw) * cp * dx - CircleLut.sin(pitch) * dy + CircleLut.cos(yaw) * cp * dz;
        return ahead < -3; // запас на двойные сундуки и погрешность таблицы
    }

    /** Рамки — это сущности, но дальность у них общая с табличками. */
    public static boolean skipFrame(Entity entity, double x, double y, double z) {
        boolean hide = (blockEntities || Ultra.enabled) && entity instanceof ItemFrameEntity
            && entity.squaredDistanceTo(x, y, z) > (double) distance * distance;
        if (hide) {
            Perf.countSkip();
        }
        return hide;
    }

    public static boolean glintOff() {
        return noGlint || Ultra.enabled;
    }

    /** Выключить ли погоду и лишние частицы. */
    public static boolean particles() {
        return noParticles || Ultra.enabled;
    }

    public static boolean blocksParticle(ParticleType<?> type) {
        return particles() && (type == ParticleTypes.PORTAL || type == ParticleTypes.REVERSE_PORTAL
            || type == ParticleTypes.RAIN || type == ParticleTypes.SNOWFLAKE
            || type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER);
    }
}
