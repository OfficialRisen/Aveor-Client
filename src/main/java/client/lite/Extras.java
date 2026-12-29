package client.lite;

import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

public class Extras {
    enum Toggle {
        CROSSHAIR("Custom crosshair"), OUTLINE("Block overlay"), LOW_HEALTH("Low health warning"),
        CHAT("Chat timestamps + anti-spam"), TNT("TNT timer"), HITMARKER("Hit marker"),
        SNEAK("Toggle sneak", false), DAY("Always day", false), WEATHER("Clear weather", false),
        FOG("No fog", false), HITBOX("Hitboxes", false),
        NOHURT("No hurt cam"), LOWFIRE("Low fire"), PHYSICS("Item physics"), FREELOOK("Freelook (hold V)"),
        CINEMATIC("Cinematic zoom"), HITCOLOR("Hit color"), BLUR("Motion blur", false),
        SMART_DC("Smart disconnect"), HAT("China hat", false), HALO("Halo", false), SB_NUMBERS("Hide red numbers"), SB_BG("Scoreboard background");

        final String title;
        final boolean initial;
        boolean on;

        Toggle(String title) { this(title, true); }

        Toggle(String title, boolean initial) {
            this.title = title;
            this.initial = initial;
        }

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
    private static long lastHit;
    private String lastMessage;
    private int repeats, lineId = 5000;

    static void load() {
        for (Toggle t : Toggle.values()) t.on = LiteClient.cfg.get("mods", t.name(), t.initial).getBoolean();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || LiteClient.mc.thePlayer == null) return;
        if (LiteClient.mc.thePlayer.hurtTime > 0 || System.currentTimeMillis() - lastHit > 3000) combo = 0;
        if (Toggle.SNEAK.on && LiteClient.mc.currentScreen == null)
            KeyBinding.setKeyBindState(LiteClient.mc.gameSettings.keyBindSneak.getKeyCode(), true);
        if (Toggle.HITBOX.on) LiteClient.mc.getRenderManager().setDebugBoundingBox(true);
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START || LiteClient.mc.theWorld == null) return;
        if (Toggle.DAY.on) LiteClient.mc.theWorld.setWorldTime(6000);
        if (Toggle.WEATHER.on) {
            LiteClient.mc.theWorld.setRainStrength(0F);
            LiteClient.mc.theWorld.setThunderStrength(0F);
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
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != LiteClient.mc.thePlayer || !(e.target instanceof EntityLivingBase)) return;
        MovingObjectPosition m = LiteClient.mc.objectMouseOver;
        if (m != null && m.hitVec != null) reach = m.hitVec.distanceTo(e.entityPlayer.getPositionEyes(1F));
        if (((EntityLivingBase) e.target).hurtTime == 0) {
            if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
            combo++;
            lastHit = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        EntityPlayerSP p = LiteClient.mc.thePlayer;
        int w = e.resolution.getScaledWidth(), h = e.resolution.getScaledHeight();
        int x = w / 2, y = h / 2;

        if (Toggle.LOW_HEALTH.on && p.getHealth() <= 6F && !p.capabilities.isCreativeMode) {
            int color = System.currentTimeMillis() % 1000 < 500 ? 0x60FF0000 : 0x30FF0000;
            Gui.drawRect(0, 0, w, 12, color);
            Gui.drawRect(0, h - 12, w, h, color);
            Gui.drawRect(0, 12, 12, h - 12, color);
            Gui.drawRect(w - 12, 12, w, h - 12, color);
        }
        if (Toggle.CROSSHAIR.on) {
            e.setCanceled(true);
            crosshair(x, y);
        }
        if (Toggle.HITMARKER.on && System.currentTimeMillis() - lastHit < 250) {
            for (int i = 3; i < 7; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Gui.drawRect(x + sx * i, y + sy * i, x + sx * i + 1, y + sy * i + 1, 0xFFFFFFFF);
                    }
                }
            }
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        LiteClient.mc.getTextureManager().bindTexture(Gui.icons);
    }

    private static void crosshair(int x, int y) {
        int color = 0xFF000000 | Setting.COLORS[Setting.CROSS_COLOR.get()];
        int size = new int[] {2, 4, 6, 8, 10}[Setting.SIZE.get()];
        int gap = new int[] {0, 1, 2, 3, 5}[Setting.GAP.get()];
        int t = Setting.THICK.get() + 1;
        int o = t / 2;
        int shape = Setting.SHAPE.get();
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

    @SubscribeEvent
    public void onOutline(DrawBlockHighlightEvent e) {
        if (!Toggle.OUTLINE.on || e.target == null
                || e.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        BlockPos pos = e.target.getBlockPos();
        net.minecraft.block.Block block = LiteClient.mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(LiteClient.mc.theWorld, pos);
        double x = e.player.lastTickPosX + (e.player.posX - e.player.lastTickPosX) * e.partialTicks;
        double y = e.player.lastTickPosY + (e.player.posY - e.player.lastTickPosY) * e.partialTicks;
        double z = e.player.lastTickPosZ + (e.player.posZ - e.player.lastTickPosZ) * e.partialTicks;
        AxisAlignedBB box = block.getSelectedBoundingBox(LiteClient.mc.theWorld, pos)
                .expand(0.002, 0.002, 0.002).offset(-x, -y, -z);
        GlStateManager.disableTexture2D();
        GL11.glLineWidth(3F);
        GlStateManager.color(0F, 1F, 1F, 1F);
        RenderGlobal.drawSelectionBoundingBox(box);
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableTexture2D();
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ClientChatReceivedEvent e) {
        if (!Toggle.CHAT.on || e.type == 2 || e.isCanceled()) return;
        String text = e.message.getFormattedText();
        if (text.equals(lastMessage)) {
            repeats++;
        } else {
            lastMessage = text;
            repeats = 1;
            lineId++;
        }
        ChatComponentText line = new ChatComponentText("\u00a77[" + new SimpleDateFormat("HH:mm").format(new Date()) + "] \u00a7r");
        line.appendSibling(e.message.createCopy());
        if (repeats > 1) line.appendSibling(new ChatComponentText(" \u00a77[x" + repeats + "]"));
        e.setCanceled(true);
        LiteClient.mc.ingameGUI.getChatGUI().printChatMessageWithOptionalDeletion(line, lineId);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (!Toggle.TNT.on) return;
        Entity view = LiteClient.mc.thePlayer;
        float pt = e.partialTicks;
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
            GlStateManager.scale(-0.027F, -0.027F, 0.027F);
            GlStateManager.disableLighting();
            LiteClient.mc.fontRendererObj.drawString(s, -LiteClient.mc.fontRendererObj.getStringWidth(s) / 2, 0, 0xFFFF55);
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }
}
