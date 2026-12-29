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
        int c = Setting.COLORS[Setting.HIT_COLOR.get()];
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
        if (System.currentTimeMillis() - leaveClicked < 3000) return;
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
        if (!Extras.Toggle.HAT.on && !Extras.Toggle.HALO.on) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(e.x, e.y + (e.entityPlayer.isSneaking() ? 1.72 : 1.95), e.z);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        if (Extras.Toggle.HAT.on) ring(Setting.HAT_COLOR, 0.55, 0, 0.28, GL11.GL_TRIANGLE_FAN);
        if (Extras.Toggle.HALO.on) {
            GL11.glLineWidth(5F);
            ring(Setting.HALO_COLOR, 0.3, 0.38, 0.38, GL11.GL_LINE_STRIP);
            GL11.glLineWidth(1F);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void ring(Setting color, double radius, double y, double apex, int mode) {
        int c = Setting.COLORS[color.get()];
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
