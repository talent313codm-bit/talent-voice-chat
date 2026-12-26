package com.talent.svc.mixin;

import com.talent.svc.SkyFx;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tints the horizon to match the sky. Water, lava and powder snow keep their normal look. */
@Mixin(FogRenderer.class)
public class FogMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void talent$horizon(Camera camera, float partial, ClientLevel level, int distance, float darkness,
            CallbackInfoReturnable<Vector4f> info) {
        if (!SkyFx.active() || camera.getFluidInCamera() != FogType.NONE) return;
        int color = SkyFx.horizonColor();
        Vector4f fog = info.getReturnValue();
        fog.set((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, fog.w);
    }
}
