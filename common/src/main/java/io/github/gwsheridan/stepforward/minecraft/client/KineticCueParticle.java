package io.github.gwsheridan.stepforward.minecraft.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;

final class KineticCueParticle extends TextureSheetParticle {
    KineticCueParticle(ClientLevel level, Vec3 origin, TextureAtlasSprite sprite) {
        super(level, origin.x, origin.y, origin.z);
        setSprite(sprite);
        hasPhysics = false;
        lifetime = 11;
        quadSize = 0.19F;
        yd = 0.018;
    }

    @Override
    public void tick() {
        super.tick();
        setAlpha(Math.min(1F, (lifetime - age) / 7F));
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
