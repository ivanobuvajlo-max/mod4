package me.armorhud.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Поля частицы для режима Fast Particles. */
@Mixin(Particle.class)
public interface ParticleAccessor {
    @Accessor("collidesWithWorld")
    void armorhud$setCollides(boolean value);

    @Accessor("maxAge")
    int armorhud$maxAge();

    @Accessor("maxAge")
    void armorhud$setMaxAge(int value);
}
