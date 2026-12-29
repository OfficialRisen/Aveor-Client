package com.aveor.mixin;

import com.aveor.AveorClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Low Fire: shift the first-person fire overlay down.
 * Inject at HEAD of the fire method and apply a translate when enabled.
 * Avoids fragile Redirect/ModifyArg target resolution on 1.8.9 MCP.
 */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRendererLowFire {

    @Inject(method = "renderFireInFirstPerson(F)V", at = @At("HEAD"))
    private void aveor$lowerFire(float partialTicks, CallbackInfo ci) {
        if (AveorClient.lowFire) {
            GlStateManager.translate(0.0F, -0.25F, 0.0F);
        }
    }
}
