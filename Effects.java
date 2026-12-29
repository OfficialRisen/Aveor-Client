package client.lite;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

public class Effects {
    private EntityLivingBase tinted;
    private int tintedHurt;
    private long leaveClicked;
    private int blurTexture = -1, blurWidth, blurHeight;
    private boolean hasFrame;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforeLiving(RenderLivingEvent.Pre e) {
        if (!Extras.Toggle.HITCOLOR.on || e.isCanceled() || e.entity.hurtTime <= 0) return;
        tinted = e.entity;
        tintedHurt = e.entity.hurtTime;
        e.entity.hurtTime = 0;
        int c = Setting.HIT_COLOR.color();
        GlStateManager.color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
    }

    @SubscribeEvent
    public void afterLiving(RenderLivingEvent.Post e) {
        if (tinted != e.entity) return;
        tinted.hurtTime = tintedHurt;
        tinted = null;
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    @SubscribeEvent
    public void onLeave(GuiScreenEvent.ActionPerformedEvent.Pre e) {
        if (!Extras.Toggle.SMART_DC.on || !(e.gui instanceof GuiIngameMenu) || e.button.id != 1
                || LiteClient.mc.isSingleplayer()) return;
        if (System.currentTimeMillis() - leaveClicked < new long[] {2000, 3000, 5000}[Setting.DC_TIME.get()]) return;
        leaveClicked = System.currentTimeMillis();
        GuiButton button = e.button;
        button.displayString = "Click again to leave";
        e.setCanceled(true);
    }

    /** Motion blur: lays a faded copy of the last frame over this one, before the HUD is drawn. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBlur(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!Extras.Toggle.BLUR.on) {
            hasFrame = false;
            return;
        }
        int w = LiteClient.mc.displayWidth, h = LiteClient.mc.displayHeight;
        if (blurTexture == -1) blurTexture = GL11.glGenTextures();
        GlStateManager.bindTexture(blurTexture);
        if (w != blurWidth || h != blurHeight) {
            blurWidth = w;
            blurHeight = h;
            hasFrame = false;
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE,
                    (java.nio.ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        if (hasFrame) {
            float alpha = new float[] {0.35F, 0.55F, 0.75F}[Setting.BLUR.get()];
            double sw = e.resolution.getScaledWidth(), sh = e.resolution.getScaledHeight();
            GlStateManager.disableDepth();
            GlStateManager.disableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(1F, 1F, 1F, alpha);
            Tessellator t = Tessellator.getInstance();
            WorldRenderer wr = t.getWorldRenderer();
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            wr.pos(0, sh, 0).tex(0, 0).endVertex();
            wr.pos(sw, sh, 0).tex(1, 0).endVertex();
            wr.pos(sw, 0, 0).tex(1, 1).endVertex();
            wr.pos(0, 0, 0).tex(0, 1).endVertex();
            t.draw();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.enableAlpha();
            GlStateManager.enableDepth();
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        hasFrame = true;
    }

    /** Cosmetics are drawn on your own player only; press F5 to see them. */
    @SubscribeEvent
    public void onPlayer(RenderPlayerEvent.Post e) {
        if (e.entityPlayer != LiteClient.mc.thePlayer || e.entityPlayer.isInvisible()) return;
        float pt = e.partialRenderTick;
        float yaw = e.entityPlayer.prevRenderYawOffset
                + (e.entityPlayer.renderYawOffset - e.entityPlayer.prevRenderYawOffset) * pt;
        double sneak = e.entityPlayer.isSneaking() ? 0.22 : 0;
        double time = System.currentTimeMillis() % 100000 / 1000.0;

        GlStateManager.pushMatrix();
        GlStateManager.translate(e.x, e.y, e.z);
        GlStateManager.rotate(-yaw, 0F, 1F, 0F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

        if (Extras.Toggle.HAT.on) ring(Setting.HAT_COLOR, 0.55, 1.95 - sneak, 2.23 - sneak, GL11.GL_TRIANGLE_FAN);
        if (Extras.Toggle.HALO.on) {
            GL11.glLineWidth(5F);
            ring(Setting.HALO_COLOR, 0.3, 2.33 - sneak, 0, GL11.GL_LINE_STRIP);
            GL11.glLineWidth(1F);
        }
        if (Extras.Toggle.CAPE.on || Extras.Toggle.CAPE_STRIPE.on) {
            double dx = e.entityPlayer.posX - e.entityPlayer.prevPosX;
            double dz = e.entityPlayer.posZ - e.entityPlayer.prevPosZ;
            double swing = 0.08 + Math.min(0.55, Math.sqrt(dx * dx + dz * dz) * 2);
            boolean striped = Extras.Toggle.CAPE_STRIPE.on;
            int main = (striped ? Setting.CAPE_B : Setting.CAPE_A).color();
            for (int i = 0; i < 6; i++) {
                double top = 1.42 - sneak - i * 0.14, bottom = top - 0.14;
                double z1 = -0.16 - swing * i / 6, z2 = -0.16 - swing * (i + 1) / 6;
                int c = striped && i % 2 == 1 ? 0xFFFFFF : main;
                quad(c, 230, -0.27, top, z1, 0.27, top, z1, 0.27, bottom, z2, -0.27, bottom, z2);
            }
        }
        if (Extras.Toggle.WINGS.on) {
            double flap = 20 + Math.sin(time * 4) * 25;
            double cos = Math.cos(Math.toRadians(flap)), sin = Math.sin(Math.toRadians(flap));
            int c = Setting.WING_COLOR.color();
            for (int side = -1; side <= 1; side += 2) {
                quad(c, 200,
                        side * 0.08, 1.3 - sneak, -0.17,
                        side * (0.08 + 0.95 * cos), 1.85 - sneak, -0.17 - 0.95 * sin,
                        side * (0.08 + 1.05 * cos), 1.25 - sneak, -0.17 - 1.05 * sin,
                        side * (0.08 + 0.45 * cos), 0.75 - sneak, -0.17 - 0.45 * sin);
            }
        }
        if (Extras.Toggle.SLIME.on) {
            double hop = Math.abs(Math.sin(time * 4)) * 0.2;
            cube(Setting.SLIME_COLOR.color(), 0.8, hop + 0.17, -0.3, 0.17);
            cube(0x111111, 0.74, hop + 0.21, -0.12, 0.03);
            cube(0x111111, 0.86, hop + 0.21, -0.12, 0.03);
        }
        if (Extras.Toggle.BEE.on) {
            double bob = 1.75 + Math.sin(time * 3) * 0.1;
            cube(Setting.BEE_COLOR.color(), -0.75, bob, 0, 0.12);
            cube(0x111111, -0.75, bob, 0, 0.125, 0.025);
            double wing = 0.1 + Math.abs(Math.sin(time * 25)) * 0.08;
            quad(0xDDEEFF, 170, -0.87, bob + 0.12, 0, -1.0, bob + 0.12 + wing, 0,
                    -0.9, bob + 0.12 + wing, -0.1, -0.8, bob + 0.12, -0.08);
            quad(0xDDEEFF, 170, -0.63, bob + 0.12, 0, -0.5, bob + 0.12 + wing, 0,
                    -0.6, bob + 0.12 + wing, -0.1, -0.7, bob + 0.12, -0.08);
        }

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void quad(int color, int alpha, double... v) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 12; i += 3)
            wr.pos(v[i], v[i + 1], v[i + 2]).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
        t.draw();
    }

    private static void cube(int color, double x, double y, double z, double r) {
        cube(color, x, y, z, r, r);
    }

    private static void cube(int color, double x, double y, double z, double r, double depth) {
        double a = x - r, b = x + r, c = y - r, d = y + r, e = z - depth, f = z + depth;
        int shade = (color >> 1) & 0x7F7F7F;
        int side = ((color >> 2) & 0x3F3F3F) * 3;
        quad(color, 255, a, d, e, b, d, e, b, d, f, a, d, f);
        quad(shade, 255, a, c, e, b, c, e, b, c, f, a, c, f);
        quad(color, 255, a, c, f, b, c, f, b, d, f, a, d, f);
        quad(side, 255, a, c, e, b, c, e, b, d, e, a, d, e);
        quad(side, 255, a, c, e, a, c, f, a, d, f, a, d, e);
        quad(side, 255, b, c, e, b, c, f, b, d, f, b, d, e);
    }

    private static void ring(Setting color, double radius, double y, double apex, int mode) {
        int c = color.color();
        GlStateManager.color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 0.8F);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer wr = t.getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION);
        if (mode == GL11.GL_TRIANGLE_FAN) wr.pos(0, apex, 0).endVertex();
        for (int i = 0; i <= 32; i++) {
            double a = Math.PI * 2 * i / 32;
            wr.pos(Math.cos(a) * radius, y, Math.sin(a) * radius).endVertex();
        }
        t.draw();
    }
}
