package com.aveor.addon;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;

/** The same swing maths vanilla uses for its capes. */
public final class CapePhysics {
    public static void apply(AbstractClientPlayer p, float t) {
        // sit clear of the jacket layer, and further out over a chestplate
        GlStateManager.func_179109_b(0, 0, p.func_82169_q(2) != null ? 0.07f : 0.02f);

        double x = lerp(p.field_71091_bM, p.field_71094_bP, t) - lerp(p.field_70169_q, p.field_70165_t, t);
        double y = lerp(p.field_71096_bN, p.field_71095_bQ, t) - lerp(p.field_70167_r, p.field_70163_u, t);
        double z = lerp(p.field_71097_bO, p.field_71085_bR, t) - lerp(p.field_70166_s, p.field_70161_v, t);
        double yaw = lerp(p.field_70760_ar, p.field_70761_aq, t) * Math.PI / 180;
        double sin = Math.sin(yaw), cos = -Math.cos(yaw);

        float lift = clamp((float) y * 10, -6, 32);
        float back = clamp((float) ((x * sin + z * cos) * 100), 0, 150);
        float side = clamp((float) ((x * cos - z * sin) * 100), -20, 20);
        float bob = (float) lerp(p.field_71107_bF, p.field_71109_bG, t);
        lift += (float) Math.sin(lerp(p.field_70141_P, p.field_70140_Q, t) * 6) * 32 * bob;

        // sneaking tilt is already applied, because the layer follows the body model
        GlStateManager.func_179114_b(6 + back / 2 + lift, 1, 0, 0);
        GlStateManager.func_179114_b(side / 2, 0, 0, 1);
        GlStateManager.func_179114_b(-side / 2, 0, 1, 0);
    }

    private static double lerp(double a, double b, float t) { return a + (b - a) * t; }

    private static float clamp(float v, float min, float max) { return Math.max(min, Math.min(max, v)); }
}
