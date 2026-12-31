package me.armorhud.mixin;

import me.armorhud.ParticleGlow;
import me.armorhud.Perf;
import me.armorhud.RenderBoost;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Перехватывает спавн частиц, чтобы добавить им Bloom-ореол. */
@Mixin(ParticleManager.class)
public class ParticleGlowMixin {
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("HEAD"), cancellable = true)
    private void armorhud$glow(ParticleEffect parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir) {
        if (RenderBoost.blocksParticle(parameters.getType())
                || me.armorhud.WorldBoost.blocksParticle(parameters.getType(), x, y, z)) {
            cir.setReturnValue(null);
            return;
        }
        ParticleGlow.spawn(parameters.getType(), x, y, z, velocityX, velocityY, velocityZ);
    }

    /** Fast Particles: без проверки столкновений с блоками и не дольше секунды. */
    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"))
    private void armorhud$fast(Particle particle, CallbackInfo ci) {
        if (Perf.particlesFast()) {
            ParticleAccessor access = (ParticleAccessor) particle;
            access.armorhud$setCollides(false);
            if (access.armorhud$maxAge() > Perf.PARTICLE_MAX_AGE) {
                access.armorhud$setMaxAge(Perf.PARTICLE_MAX_AGE);
            }
        }
    }
}
