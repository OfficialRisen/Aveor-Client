package com.aveor.mixin;

import com.aveor.AveorClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Low Fire for 1.8.9: first-person fire is drawn in ItemRenderer, not EntityRenderer.
 * Inject at HEAD and shift the overlay down when the setting is on.
 */
@Mixin(ItemRenderer.class)
public abstract class MixinEntityRendererLowFire {

    @Inject(method = "renderFireInFirstPerson(F)V", at = @At("HEAD"))
    private void aveor$lowerFire(float partialTicks, CallbackInfo ci) {
        if (AveorClient.lowFire) {
            GlStateManager.translate(0.0F, -0.3F, 0.0F);
        }
    }
}
