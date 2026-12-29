package com.aveor.mixin;

import com.aveor.AveorClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lowers the first-person fire overlay instead of hiding it completely. */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRendererLowFire {
    @Redirect(
        method = "renderFireInFirstPerson",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;translate(FFF)V")
    )
    private void aveor$lowerFireOverlay(float x, float y, float z) {
        GlStateManager.translate(x, AveorClient.lowFire ? y - 0.25F : y, z);
    }
}
