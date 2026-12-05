package dev.vfxlab.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

final class MossSpore extends TextureSheetParticle {
    private MossSpore(ClientLevel level, double x, double y, double z,
                      double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = dx;
        yd = dy;
        zd = dz;
        gravity = 0.0F;
        friction = 0.985F;
        hasPhysics = false;
        lifetime = 28 + random.nextInt(13);
        quadSize = 0.14F + random.nextFloat() * 0.09F;
        pickSprite(sprites);
        setAlpha(0.04F);
    }

    @Override
    public void tick() {
        super.tick();
        float in = Math.min(age / 7.0F, 1.0F);
        float out = Math.clamp((lifetime - age) / 15.0F, 0.0F, 1.0F);
        setAlpha(in * out * 0.75F);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double dx, double dy, double dz) {
            return new MossSpore(level, x, y, z, dx, dy, dz, sprites);
        }
    }
}
