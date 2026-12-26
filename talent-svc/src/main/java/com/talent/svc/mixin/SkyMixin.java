package com.talent.svc.mixin;

import com.talent.svc.SkyFx;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void talent$sky(ClientLevel level, float partial, Camera camera, SkyRenderState state, CallbackInfo info) {
        if (!SkyFx.active()) return;
        state.skyColor = SkyFx.skyColor();
        state.sunriseAndSunsetColor = 0;
        state.starBrightness = 1.0f;
    }
}
