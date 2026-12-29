package client.lite;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class Extras {
    enum Toggle {
        CROSSHAIR("Custom crosshair", "Your own crosshair shape and color"),
        OUTLINE("Block overlay", "Colored box on the block you look at"),
        HITMARKER("Hit marker", "Mark on screen when you hit something"),
        HITCOLOR("Hit color", "Color of players and mobs when hurt"),
        PARTICLES("Hit particles", "Extra particles when you hit"),
        LOW_HEALTH("Low health warning", "Screen edges flash at low health"),
        DURABILITY("Durability alert", "Warns when your held item is nearly broken"),
        CHAT("Chat tools", "Timestamps and repeated message stacking"),
        TNT("TNT timer", "Countdown above lit TNT"),
        SNEAK("Toggle sneak", "Stay sneaking without holding the key", false),
        DAY("Time changer", "Changes the time only on your screen", false),
        WEATHER("Weather changer", "Rain or snow only on your screen", false),
        FOG("No fog", "Removes distance fog", false),
        HITBOX("Hitboxes", "Shows entity hitboxes", false),
        NOHURT("No hurt cam", "No screen shake when hurt"),
        LOWFIRE("Low fire", "Fire covers less of the screen"),
        PHYSICS("Item physics", "Dropped items lie flat"),
        FREELOOK("Freelook", "Hold the key to look around"),
        CINEMATIC("Zoom", "Hold the key to zoom, scroll to adjust"),
        BLUR("Motion blur", "Leaves a soft trail when you move", false),
        SMART_DC("Smart disconnect", "Asks twice before leaving a server"),
        SB_NUMBERS("Hide red numbers", ""),
        SB_BG("Scoreboard background", ""),
        HAT("China hat", "Cone hat (press F5 to see)", false),
        HALO("Halo", "Ring over your head", false),
        CAPE("Plain cape", "One color cape", false),
        CAPE_STRIPE("Striped cape", "Cape with stripes", false),
        WINGS("Wings", "Flapping wings", false),
        SLIME("Slime pet", "A small slime that follows you", false),
        BEE("Bee pet", "A bee that flies by your shoulder", false);

        final String title, about;
        final boolean initial;
        boolean on;

        Toggle(String title, String about) { this(title, about, true); }

        Toggle(String title, String about, boolean initial) {
            this.title = title;
            this.about = about;
            this.initial = initial;
        }

        boolean cosmetic() { return ordinal() >= HAT.ordinal(); }

        void flip() {
            on = !on;
            LiteClient.save(name(), on);
            if (this == HITBOX) LiteClient.mc.getRenderManager().setDebugBoundingBox(on);
            if (this == SNEAK && !on) {
                int code = LiteClient.mc.gameSettings.keyBindSneak.getKeyCode();
                KeyBinding.setKeyBindState(code, code > 0 && Keyboard.isKeyDown(code));
            }
        }
    }

    static double reach;
    static int combo;
    private static long lastHit, lastMark;
    private final Random random = new Random();
    private String lastMessage;
    private int repeats, lineId = 5000;

    static void load() {
        for (Toggle t : Toggle.values()) t.on = LiteClient.cfg.get("mods", t.name(), t.initial).getBoolean();
    }

    private void mark() {
        if (System.currentTimeMillis() - lastMark < 100) return;
        lastMark = System.currentTimeMillis();
        if (Toggle.HITMARKER.on && Setting.MARK_SOUND.get() == 1)
            LiteClient.mc.thePlayer.playSound("random.orb", 0.3F, 1.6F);
    }

    @SubscribeEvent
    public void onClick(MouseEvent e) {
        MovingObjectPosition m = LiteClient.mc.objectMouseOver;
        if (e.button == 0 && e.buttonstate && LiteClient.mc.currentScreen == null && m != null
                && m.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) mark();
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != LiteClient.mc.thePlayer) return;
        mark();
        if (Toggle.PARTICLES.on) {
            int type = Setting.PARTICLE.get();
            if (type != 1) LiteClient.mc.effectRenderer.emitParticleAtEntity(e.target, EnumParticleTypes.CRIT_MAGIC);
            if (type != 0) LiteClient.mc.effectRenderer.emitParticleAtEntity(e.target, EnumParticleTypes.CRIT);
        }
        if (!(e.target instanceof EntityLivingBase)) return;
        MovingObjectPosition m = LiteClient.mc.objectMouseOver;
        if (m != null && m.hitVec != null) reach = m.hitVec.distanceTo(e.entityPlayer.getPositionEyes(1F));
        if (((EntityLivingBase) e.target).hurtTime == 0) {
            if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
            combo++;
            lastHit = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || LiteClient.mc.thePlayer == null) return;
        EntityPlayerSP p = LiteClient.mc.thePlayer;
        if (p.hurtTime > 0 || System.currentTimeMillis() - lastHit > 3000) combo = 0;
        if (Toggle.SNEAK.on && LiteClient.mc.currentScreen == null)
            KeyBinding.setKeyBindState(LiteClient.mc.gameSettings.keyBindSneak.getKeyCode(), true);
        if (Toggle.HITBOX.on) LiteClient.mc.getRenderManager().setDebugBoundingBox(true);
        if (Toggle.WEATHER.on && Setting.WEATHER.get() == 2 && !LiteClient.mc.isGamePaused()) {
            for (int i = 0; i < 60; i++) {
                LiteClient.mc.theWorld.spawnParticle(EnumParticleTypes.SNOW_SHOVEL,
                        p.posX + random.nextDouble() * 24 - 12, p.posY + 2 + random.nextDouble() * 8,
                        p.posZ + random.nextDouble() * 24 - 12, 0, -0.05, 0);
            }
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START || LiteClient.mc.theWorld == null) return;
        if (Toggle.DAY.on)
            LiteClient.mc.theWorld.setWorldTime(new int[] {1000, 6000, 12500, 18000}[Setting.TIME.get()]);
        if (Toggle.WEATHER.on) {
            int type = Setting.WEATHER.get();
            LiteClient.mc.theWorld.setRainStrength(type == 1 || type == 3 ? 1F : 0F);
            LiteClient.mc.theWorld.setThunderStrength(type == 3 ? 1F : 0F);
        }
    }

    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.FogDensity e) {
        if (!Toggle.FOG.on) return;
        GlStateManager.setFog(GL11.GL_EXP);
        e.density = 0F;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        EntityPlayerSP p = LiteClient.mc.thePlayer;
        int w = e.resolution.getScaledWidth(), h = e.resolution.getScaledHeight();
        int x = w / 2, y = h / 2;

        float limit = new float[] {4F, 6F, 10F}[Setting.HEALTH_AT.get()];
        if (Toggle.LOW_HEALTH.on && p.getHealth() <= limit && !p.capabilities.isCreativeMode) {
            int alpha = System.currentTimeMillis() % 1000 < 500 ? 0x60000000 : 0x30000000;
            int color = alpha | Setting.HEALTH_COLOR.color();
            Gui.drawRect(0, 0, w, 12, color);
            Gui.drawRect(0, h - 12, w, h, color);
            Gui.drawRect(0, 12, 12, h - 12, color);
            Gui.drawRect(w - 12, 12, w, h - 12, color);
        }
        ItemStack held = p.getHeldItem();
        if (Toggle.DURABILITY.on && held != null && held.isItemStackDamageable()) {
            int left = held.getMaxDamage() - held.getItemDamage();
            if (left * 10 < held.getMaxDamage() * (Setting.DURA_AT.get() + 1))
                LiteClient.mc.fontRendererObj.drawStringWithShadow("Low durability: " + left, x - 45, y + 24, 0xFF5555);
        }
        if (Toggle.CROSSHAIR.on) {
            e.setCanceled(true);
            crosshair(x, y);
        }
        long duration = new long[] {200, 400, 800}[Setting.MARK_TIME.get()];
        if (Toggle.HITMARKER.on && System.currentTimeMillis() - lastMark < duration) marker(x, y);
        GlStateManager.color(1F, 1F, 1F, 1F);
        LiteClient.mc.getTextureManager().bindTexture(Gui.icons);
    }

    private static void marker(int x, int y) {
        int color = 0xFF000000 | Setting.MARK_COLOR.color();
        int length = new int[] {4, 7, 11}[Setting.MARK_SIZE.get()];
        int t = Setting.MARK_THICK.get() + 1;
        for (int i = 4; i < 4 + length; i++) {
            for (int s = -1; s <= 1; s += 2) {
                for (int u = -1; u <= 1; u += 2) {
                    int px = x + s * i, py = y + u * i;
                    if (Setting.MARK_STYLE.get() == 1) {
                        px = u > 0 ? x + s * i : x;
                        py = u > 0 ? y : y + s * i;
                    }
                    Gui.drawRect(px, py, px + t, py + t, color);
                }
            }
        }
    }

    private static void crosshair(int x, int y) {
        int color = 0xFF000000 | Setting.CROSS_COLOR.color();
        int size = new int[] {2, 4, 6, 8, 10}[Setting.SIZE.get()];
        int gap = new int[] {0, 1, 2, 3, 5}[Setting.GAP.get()];
        int t = Setting.THICK.get() + 1;
        int o = t / 2;
        int shape = Setting.SHAPE.get();
        if (Setting.CENTER_DOT.get() == 1) Gui.drawRect(x - o, y - o, x - o + t, y - o + t, color);
        if (shape == 1) {
            Gui.drawRect(x - t, y - t, x + t, y + t, color);
        } else if (shape == 2) {
            for (int a = 0; a < 360; a += 6) {
                int px = x + (int) Math.round(Math.cos(Math.toRadians(a)) * (size + gap));
                int py = y + (int) Math.round(Math.sin(Math.toRadians(a)) * (size + gap));
                Gui.drawRect(px, py, px + t, py + t, color);
            }
        } else if (shape == 4) {
            int r = size / 2 + gap + 1;
            Gui.drawRect(x - r, y - r, x + r, y - r + t, color);
            Gui.drawRect(x - r, y + r - t, x + r, y + r, color);
            Gui.drawRect(x - r, y - r + t, x - r + t, y + r - t, color);
            Gui.drawRect(x + r - t, y - r + t, x + r, y + r - t, color);
        } else {
            Gui.drawRect(x - gap - size, y - o, x - gap, y - o + t, color);
            Gui.drawRect(x + gap + 1, y - o, x + gap + 1 + size, y - o + t, color);
            Gui.drawRect(x - o, y + gap + 1, x - o + t, y + gap + 1 + size, color);
            if (shape == 0) Gui.drawRect(x - o, y - gap - size, x - o + t, y - gap, color);
        }
    }

    /** Stops the normal black outline, because onWorld draws the colored one. */
    @SubscribeEvent
    public void onOutline(DrawBlockHighlightEvent e) {
        if (Toggle.OUTLINE.on) e.setCanceled(true);
    }

    /** Drawn here rather than in the highlight event, which is skipped in adventure-mode lobbies. */
    private void outline(float pt) {
        MovingObjectPosition m = LiteClient.mc.objectMouseOver;
        if (m == null || m.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        Entity view = LiteClient.mc.thePlayer;
        BlockPos pos = m.getBlockPos();
        net.minecraft.block.Block block = LiteClient.mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(LiteClient.mc.theWorld, pos);
        AxisAlignedBB b = block.getSelectedBoundingBox(LiteClient.mc.theWorld, pos).expand(0.003, 0.003, 0.003).offset(
                -(view.lastTickPosX + (view.posX - view.lastTickPosX) * pt),
                -(view.lastTickPosY + (view.posY - view.lastTickPosY) * pt),
                -(view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt));
        int color = Setting.OUTLINE_COLOR.color();
        int r = color >> 16 & 255, g = color >> 8 & 255, bl = color & 255;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();
        int fill = new int[] {0, 45, 110}[Setting.OUTLINE_FILL.get()];
        if (fill > 0) {
            double[][] faces = {
                    {b.minX, b.minY, b.minZ, b.maxX, b.minY, b.minZ, b.maxX, b.minY, b.maxZ, b.minX, b.minY, b.maxZ},
                    {b.minX, b.maxY, b.minZ, b.maxX, b.maxY, b.minZ, b.maxX, b.maxY, b.maxZ, b.minX, b.maxY, b.maxZ},
                    {b.minX, b.minY, b.minZ, b.maxX, b.minY, b.minZ, b.maxX, b.maxY, b.minZ, b.minX, b.maxY, b.minZ},
                    {b.minX, b.minY, b.maxZ, b.maxX, b.minY, b.maxZ, b.maxX, b.maxY, b.maxZ, b.minX, b.maxY, b.maxZ},
                    {b.minX, b.minY, b.minZ, b.minX, b.minY, b.maxZ, b.minX, b.maxY, b.maxZ, b.minX, b.maxY, b.minZ},
                    {b.maxX, b.minY, b.minZ, b.maxX, b.minY, b.maxZ, b.maxX, b.maxY, b.maxZ, b.maxX, b.maxY, b.minZ}};
            Tessellator t = Tessellator.getInstance();
            WorldRenderer wr = t.getWorldRenderer();
            wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (double[] f : faces)
                for (int i = 0; i < 12; i += 3) wr.pos(f[i], f[i + 1], f[i + 2]).color(r, g, bl, fill).endVertex();
            t.draw();
        }
        GL11.glLineWidth(Setting.OUTLINE_WIDTH.get() * 2 + 1);
        RenderGlobal.drawOutlinedBoundingBox(b, r, g, bl, 255);
        GL11.glLineWidth(1F);
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ClientChatReceivedEvent e) {
        if (!Toggle.CHAT.on || e.type == 2 || e.isCanceled()) return;
        String text = e.message.getFormattedText();
        if (Setting.CHAT_STACK.get() == 1 && text.equals(lastMessage)) {
            repeats++;
        } else {
            lastMessage = text;
            repeats = 1;
            lineId++;
        }
        ChatComponentText line = new ChatComponentText(Setting.CHAT_TIME.get() == 1
                ? "\u00a77[" + new SimpleDateFormat("HH:mm").format(new Date()) + "] \u00a7r" : "");
        line.appendSibling(e.message.createCopy());
        if (repeats > 1) line.appendSibling(new ChatComponentText(" \u00a77[x" + repeats + "]"));
        e.setCanceled(true);
        LiteClient.mc.ingameGUI.getChatGUI().printChatMessageWithOptionalDeletion(line, lineId);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (Toggle.OUTLINE.on) outline(e.partialTicks);
        if (!Toggle.TNT.on) return;
        Entity view = LiteClient.mc.thePlayer;
        float pt = e.partialTicks;
        float size = new float[] {0.02F, 0.03F, 0.045F}[Setting.TNT_SIZE.get()];
        for (Entity entity : LiteClient.mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityTNTPrimed) || view.getDistanceSqToEntity(entity) > 1024) continue;
            String s = String.format("%.1fs", Math.max(0, ((EntityTNTPrimed) entity).fuse) / 20F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(
                    entity.posX - (view.lastTickPosX + (view.posX - view.lastTickPosX) * pt),
                    entity.posY + 1.5 - (view.lastTickPosY + (view.posY - view.lastTickPosY) * pt),
                    entity.posZ - (view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt));
            GlStateManager.rotate(-LiteClient.mc.getRenderManager().playerViewY, 0, 1, 0);
            GlStateManager.rotate(LiteClient.mc.getRenderManager().playerViewX, 1, 0, 0);
            GlStateManager.scale(-size, -size, size);
            GlStateManager.disableLighting();
            LiteClient.mc.fontRendererObj.drawString(s, -LiteClient.mc.fontRendererObj.getStringWidth(s) / 2, 0,
                    Setting.TNT_COLOR.color());
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }
}
