package com.aveor;

import java.io.*;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

@Mod(modid = "aveorclient", version = "1.1.0", clientSideOnly = true)
public class AveorClient {
    static final String[] NAMES = {"FPS", "CPS", "XYZ Coords", "Name Tag", "Armor Status", "Toggle Sprint",
        "Toggle Sneak", "Crosshair", "Block Overlay", "Hit Marker", "TNT Timer", "Rain", "Snow", "Fullbright", "Zoom",
        "Item Physics", "Dia Chestplate", "Flame Cape", "Star Cape", "Wings", "Cube Pet", "Chick Pet"};
    static final int FPS = 0, CPS = 1, XYZ = 2, NAME = 3, ARMOR = 4, SPRINT = 5, SNEAK = 6, CROSS = 7,
        BLOCK = 8, HIT = 9, TNT = 10, RAIN = 11, SNOW = 12, BRIGHT = 13, ZOOM = 14,
        PHYSICS = 15, CHEST = 16, CAPE1 = 17, CAPE2 = 18, WINGS = 19, CUBE = 20, CHICK = 21;
    static final float[] SIZES = {1F, 1.25F, 1.5F, 2F, 0.75F};
    static final String[] COLOR_NAMES = {"White", "Red", "Green", "Blue", "Yellow", "Pink", "Aqua", "Orange", "Rainbow"};
    static final int[] size = new int[NAMES.length], style = new int[NAMES.length];
    static final int[] COLORS = {0xFFFFFF, 0xFF4444, 0x44FF66, 0x44AAFF, 0xFFDD33, 0xFF66DD, 0x33FFEE, 0xFF9922};
    static final boolean[] on = new boolean[NAMES.length];
    static final int[] color = new int[NAMES.length];

    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeyBinding menuKey = key("Open mod menu", Keyboard.KEY_RSHIFT);
    private final KeyBinding sprintKey = key("Toggle sprint", Keyboard.KEY_G);
    private final KeyBinding sneakKey = key("Toggle sneak", Keyboard.KEY_B);
    private final KeyBinding zoomKey = key("Zoom (hold)", Keyboard.KEY_C);
    private final List<Long> left = new ArrayList<Long>(), right = new ArrayList<Long>();
    private boolean sprinting, sneaking, rained, brightApplied, zooming;
    private float oldGamma, oldFov;
    private long hitAt;

    private static KeyBinding key(String name, int code) {
        KeyBinding k = new KeyBinding(name, code, "Aveor Client");
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        color[CHEST] = 6; color[CAPE1] = 1; color[CAPE2] = 3; color[CUBE] = 2; color[CHICK] = 4;
        for (int i = 0; i < on.length; i++) on[i] = i < ARMOR + 1 || i == CROSS || i == BLOCK || i == HIT || i == TNT;
        load();
        Extras.install();
        MinecraftForge.EVENT_BUS.register(this);
    }

    static File file() { return new File(Minecraft.getMinecraft().mcDataDir, "config/aveorclient.properties"); }

    static void load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            for (int i = 0; i < on.length; i++) {
                on[i] = Boolean.parseBoolean(p.getProperty("on" + i, "" + on[i]));
                color[i] = Integer.parseInt(p.getProperty("color" + i, "" + color[i])) % COLOR_NAMES.length;
                size[i] = Integer.parseInt(p.getProperty("size" + i, "0")) % SIZES.length;
                style[i] = Integer.parseInt(p.getProperty("style" + i, "0")) % 3;
            }
        } catch (Exception ignored) { }
    }

    static void save() {
        Properties p = new Properties();
        for (int i = 0; i < on.length; i++) {
            p.setProperty("on" + i, "" + on[i]);
            p.setProperty("color" + i, "" + color[i]);
            p.setProperty("size" + i, "" + size[i]);
            p.setProperty("style" + i, "" + style[i]);
        }
        try (OutputStream out = new FileOutputStream(file())) { p.store(out, "Aveor Client"); }
        catch (IOException ex) { ex.printStackTrace(); }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        if (menuKey.isPressed()) mc.displayGuiScreen(new Menu());
        while (sprintKey.isPressed()) { sprinting = !sprinting; if (!sprinting) release(mc.gameSettings.keyBindSprint); }
        while (sneakKey.isPressed()) { sneaking = !sneaking; if (!sneaking) release(mc.gameSettings.keyBindSneak); }
        if (on[SPRINT] && sprinting) hold(mc.gameSettings.keyBindSprint);
        if (on[SNEAK] && sneaking && mc.currentScreen == null) hold(mc.gameSettings.keyBindSneak);

        if (on[RAIN]) { mc.theWorld.setRainStrength(1F); rained = true; }
        else if (rained) { mc.theWorld.setRainStrength(0F); rained = false; }
        if (on[SNOW] && !mc.isGamePaused()) {
            Random r = mc.theWorld.rand;
            for (int i = 0; i < (int) (25 * SIZES[size[SNOW]]); i++)
                mc.theWorld.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, mc.thePlayer.posX + r.nextInt(24) - 12,
                    mc.thePlayer.posY + 2 + r.nextInt(6), mc.thePlayer.posZ + r.nextInt(24) - 12, 0, -0.1, 0);
        }
        if (on[BRIGHT]) {
            if (!brightApplied) { oldGamma = mc.gameSettings.gammaSetting; brightApplied = true; }
            mc.gameSettings.gammaSetting = 10F;
        } else if (brightApplied) { mc.gameSettings.gammaSetting = oldGamma; brightApplied = false; }

        boolean want = on[ZOOM] && zoomKey.isKeyDown() && mc.currentScreen == null;
        if (want && !zooming) { oldFov = mc.gameSettings.fovSetting; mc.gameSettings.fovSetting = 30F / SIZES[size[ZOOM]]; zooming = true; }
        else if (!want && zooming) { mc.gameSettings.fovSetting = oldFov; zooming = false; }
    }

    static int rgb(int id) {
        if (color[id] < COLORS.length) return COLORS[color[id]];
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000F, .8F, 1F) & 0xFFFFFF;
    }

    private void hold(KeyBinding k) { KeyBinding.setKeyBindState(k.getKeyCode(), true); }

    private void release(KeyBinding k) { KeyBinding.setKeyBindState(k.getKeyCode(), false); }

    @SubscribeEvent
    public void mouse(MouseEvent e) {
        if (e.buttonstate && e.button == 0) left.add(System.currentTimeMillis());
        if (e.buttonstate && e.button == 1) right.add(System.currentTimeMillis());
    }

    private int cps(List<Long> clicks) {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.get(0) > 1000) clicks.remove(0);
        return clicks.size();
    }

    @SubscribeEvent
    public void crosshair(RenderGameOverlayEvent.Pre e) {
        if (!on[CROSS] || e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        e.setCanceled(true);
        int x = e.resolution.getScaledWidth() / 2, y = e.resolution.getScaledHeight() / 2, c = 0xFF000000 | rgb(CROSS);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(SIZES[size[CROSS]], SIZES[size[CROSS]], 1);
        if (style[CROSS] == 1) Gui.drawRect(-1, -1, 2, 2, c);
        else if (style[CROSS] == 2) square(4, c);
        else {
            Gui.drawRect(-6, 0, -2, 1, c);
            Gui.drawRect(3, 0, 7, 1, c);
            Gui.drawRect(0, -6, 1, -2, c);
            Gui.drawRect(0, 3, 1, 7, c);
        }
        GlStateManager.popMatrix();
    }

    private void square(int r, int c) {
        Gui.drawRect(-r, -r, r + 1, -r + 1, c);
        Gui.drawRect(-r, r, r + 1, r + 1, c);
        Gui.drawRect(-r, -r, -r + 1, r + 1, c);
        Gui.drawRect(r, -r, r + 1, r + 1, c);
    }

    private void text(String t, int x, int y, int mod) {
        float k = SIZES[size[mod]];
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(k, k, 1);
        if (style[mod] == 2) Gui.drawRect(-2, -2, mc.fontRendererObj.getStringWidth(t) + 2, 9, 0x90000000);
        mc.fontRendererObj.drawString(t, 0, 0, 0xFF000000 | rgb(mod), style[mod] == 0);
        GlStateManager.popMatrix();
    }

    private int line(int mod) { return (int) (12 * SIZES[size[mod]]); }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.showDebugInfo) return;
        int y = 4, w = e.resolution.getScaledWidth(), h = e.resolution.getScaledHeight();
        if (on[FPS]) { text("FPS : " + Minecraft.getDebugFPS(), 4, y, FPS); y += line(FPS); }
        if (on[CPS]) { text("CPS : " + cps(left) + " : " + cps(right), 4, y, CPS); y += line(CPS); }
        if (on[XYZ]) {
            text(String.format("X: %.1f  Y: %.1f  Z: %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ), 4, y, XYZ);
            y += line(XYZ);
        }
        if (on[SPRINT] && sprinting) { text("[Sprinting]", 4, y, SPRINT); y += line(SPRINT); }
        if (on[SNEAK] && sneaking) { text("[Sneaking]", 4, y, SNEAK); y += line(SNEAK); }
        if (on[NAME]) {
            String n = mc.getSession().getUsername();
            text(n, w - (int) (mc.fontRendererObj.getStringWidth(n) * SIZES[size[NAME]]) - 4, 4, NAME);
        }
        if (on[ARMOR]) {
            int ay = h - 50;
            for (ItemStack s : mc.thePlayer.inventory.armorInventory) {
                if (s != null && s.isItemStackDamageable()) {
                    text(s.getDisplayName() + " " + (s.getMaxDamage() - s.getItemDamage()), 4, ay, ARMOR);
                    ay -= line(ARMOR);
                }
            }
        }
        if (on[HIT] && System.currentTimeMillis() - hitAt < 250) {
            int x = w / 2, cy = h / 2, c = 0xFF000000 | rgb(HIT);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, cy, 0);
            GlStateManager.scale(SIZES[size[HIT]], SIZES[size[HIT]], 1);
            if (style[HIT] == 2) square(7, c);
            else {
                if (style[HIT] == 1) GlStateManager.rotate(45, 0, 0, 1);
                for (int i = 4; i < 9; i++)
                    for (int sx = -1; sx <= 1; sx += 2)
                        for (int sy = -1; sy <= 1; sy += 2)
                            Gui.drawRect(sx * i, sy * i, sx * i + 1, sy * i + 1, c);
            }
            GlStateManager.popMatrix();
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent e) {
        if (e.entityPlayer == mc.thePlayer) hitAt = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void block(DrawBlockHighlightEvent e) {
        if (!on[BLOCK] || e.target == null || e.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        e.setCanceled(true);
        BlockPos pos = e.target.getBlockPos();
        Block b = mc.theWorld.getBlockState(pos).getBlock();
        b.setBlockBoundsBasedOnState(mc.theWorld, pos);
        Entity p = e.player;
        float t = e.partialTicks;
        AxisAlignedBB a = b.getSelectedBoundingBox(mc.theWorld, pos).expand(0.003, 0.003, 0.003).offset(
            -(p.lastTickPosX + (p.posX - p.lastTickPosX) * t),
            -(p.lastTickPosY + (p.posY - p.lastTickPosY) * t),
            -(p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * t));
        int c = rgb(BLOCK);
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        GL11.glLineWidth(4F * SIZES[size[BLOCK]]);
        double[] xs = {a.minX, a.maxX}, ys = {a.minY, a.maxY}, zs = {a.minZ, a.maxZ};
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 2; i++)
            for (int j = 0; j < 2; j++) {
                GL11.glVertex3d(xs[0], ys[i], zs[j]); GL11.glVertex3d(xs[1], ys[i], zs[j]);
                GL11.glVertex3d(xs[i], ys[0], zs[j]); GL11.glVertex3d(xs[i], ys[1], zs[j]);
                GL11.glVertex3d(xs[i], ys[j], zs[0]); GL11.glVertex3d(xs[i], ys[j], zs[1]);
            }
        GL11.glEnd();
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    @SubscribeEvent
    public void tnt(RenderWorldLastEvent e) {
        if (!on[TNT]) return;
        RenderManager rm = mc.getRenderManager();
        float t = e.partialTicks;
        for (Entity en : mc.theWorld.loadedEntityList) {
            if (!(en instanceof EntityTNTPrimed)) continue;
            String s = String.format("%.1fs", Math.max(0, ((EntityTNTPrimed) en).fuse - t) / 20F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(en.lastTickPosX + (en.posX - en.lastTickPosX) * t - rm.viewerPosX,
                en.lastTickPosY + (en.posY - en.lastTickPosY) * t - rm.viewerPosY + 1.5,
                en.lastTickPosZ + (en.posZ - en.lastTickPosZ) * t - rm.viewerPosZ);
            GlStateManager.rotate(-rm.playerViewY, 0, 1, 0);
            GlStateManager.rotate(rm.playerViewX, 1, 0, 0);
            float k = 0.03F * SIZES[size[TNT]];
            GlStateManager.scale(-k, -k, k);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            text(s, -mc.fontRendererObj.getStringWidth(s) / 2, 0, TNT);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }

    static String[] styles(int id) {
        if (id == CROSS) return new String[] {"Cross", "Dot", "Square"};
        if (id == HIT) return new String[] {"X", "Plus", "Square"};
        if (id <= SNEAK) return new String[] {"Shadow", "Plain", "Boxed"};
        if (id == ARMOR) return new String[] {"Shadow", "Plain", "Boxed"};
        return null;
    }

    static class Menu extends GuiScreen {
        private final boolean cosmetics;
        private static final int PURPLE = 0xFF9B5CF6, PANEL = 0xE9161420, CARD = 0xFF242131;
        private static final int TILE_W = 178, TILE_H = 34, GAP = 7;
        private int scroll;
        Menu() { this(false); }
        Menu(boolean cosmetics) { this.cosmetics = cosmetics; }

        @Override public void initGui() { buttonList.clear(); scroll = Math.max(0, scroll); }
        private int first() { return cosmetics ? CHEST : 0; }
        private int end() { return cosmetics ? NAMES.length : CHEST; }
        private int columns() { return Math.max(1, Math.min(3, (width - 48) / (TILE_W + GAP))); }
        private int left() { return (width - columns() * (TILE_W + GAP) + GAP) / 2; }
        private int top() { return 48; }
        private int tileX(int n) { return left() + n % columns() * (TILE_W + GAP); }
        private int tileY(int n) { return top() + (n / columns() - scroll) * (TILE_H + GAP); }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawDefaultBackground();
            drawRect(0, 0, width, height, 0x99080610);
            int l = Math.max(12, left() - 12), r = Math.min(width - 12, left() + columns() * (TILE_W + GAP) - GAP + 12);
            drawRect(l, 8, r, height - 8, PANEL);
            drawCenteredString(fontRendererObj, cosmetics ? "AVEOR  /  COSMETICS" : "AVEOR CLIENT", width / 2, 17, 0xFFFFFFFF);
            drawCenteredString(fontRendererObj, "RIGHT SHIFT  •  MOD CONFIGURATION", width / 2, 31, 0xFFAAA3B8);
            int count = end() - first();
            for (int n = 0; n < count; n++) {
                int id = first() + n, x = tileX(n), y = tileY(n);
                if (y < top() || y + TILE_H > height - 32) continue;
                boolean hover = mx >= x && mx < x + TILE_W && my >= y && my < y + TILE_H;
                drawRect(x, y, x + TILE_W, y + TILE_H, hover ? 0xFF39334C : CARD);
                drawRect(x, y, x + 3, y + TILE_H, on[id] ? PURPLE : 0xFF55515F);
                fontRendererObj.drawString(NAMES[id], x + 11, y + 7, 0xFFF1EEF8);
                // Clickable purple/neutral state pill; gear affordance is always present.
                int sx = x + TILE_W - 66;
                drawRect(sx, y + 7, sx + 42, y + 27, on[id] ? PURPLE : 0xFF45414D);
                drawCenteredString(fontRendererObj, on[id] ? "ON" : "OFF", sx + 21, y + 13, 0xFFFFFFFF);
                drawRect(x + TILE_W - 20, y + 7, x + TILE_W - 5, y + 27, 0xFF373143);
                drawCenteredString(fontRendererObj, "⚙", x + TILE_W - 12, y + 13, 0xFFD9C5FF);
            }
            drawCenteredString(fontRendererObj, "[ ]  Move HUD     " + (cosmetics ? "Back to Mods" : "Cosmetics"), width / 2, height - 22, 0xFFD9C5FF);
            super.drawScreen(mx, my, partial);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 0 && my >= height - 34) {
                if (cosmetics) mc.displayGuiScreen(new Menu(false));
                else mc.displayGuiScreen(new HudEditor());
                return;
            }
            if (button == 0) {
                int count = end() - first();
                for (int n = 0; n < count; n++) {
                    int id = first() + n, x = tileX(n), y = tileY(n);
                    if (y < top() || y + TILE_H > height - 32 || mx < x || mx >= x + TILE_W || my < y || my >= y + TILE_H) continue;
                    if (mx >= x + TILE_W - 25) mc.displayGuiScreen(new Options(id, cosmetics));
                    else {
                        on[id] = !on[id];
                        if (on[id] && id == CAPE1) on[CAPE2] = false;
                        if (on[id] && id == CAPE2) on[CAPE1] = false;
                        save();
                    }
                    return;
                }
            }
            super.mouseClicked(mx, my, button);
        }
        @Override public void handleMouseInput() throws IOException {
            super.handleMouseInput(); int wheel = org.lwjgl.input.Mouse.getEventDWheel();
            if (wheel != 0) scroll = Math.max(0, Math.min((end() - first() + columns() - 1) / columns(), scroll + (wheel < 0 ? 1 : -1)));
        }
        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    static class HudEditor extends GuiScreen {
        @Override public void drawScreen(int mx, int my, float partial) {
            drawDefaultBackground();
            drawCenteredString(fontRendererObj, "HUD EDITOR", width / 2, height / 2 - 18, 0xFF9B5CF6);
            drawCenteredString(fontRendererObj, "HUD placement editing is not yet implemented in this source version.", width / 2, height / 2, 0xFFFFFFFF);
            drawCenteredString(fontRendererObj, "Press ESC to return", width / 2, height / 2 + 16, 0xFFAAA3B8);
            super.drawScreen(mx, my, partial);
        }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    static class Options extends GuiScreen {
        private final int id;
        private final boolean cosmetics;

        Options(int id, boolean cosmetics) { this.id = id; this.cosmetics = cosmetics; }

        @Override
        public void initGui() {
            buttonList.clear();
            buttonList.add(new GuiButton(0, width / 2 - 100, 50, "Color: " + COLOR_NAMES[color[id]]));
            buttonList.add(new GuiButton(1, width / 2 - 100, 74, "Size / strength: " + SIZES[size[id]] + "x"));
            if (styles(id) != null) buttonList.add(new GuiButton(2, width / 2 - 100, 98, "Style: " + styles(id)[style[id]]));
            buttonList.add(new GuiButton(3, width / 2 - 100, 134, "Done"));
        }

        @Override
        protected void actionPerformed(GuiButton b) {
            if (b.id == 0) color[id] = (color[id] + 1) % COLOR_NAMES.length;
            if (b.id == 1) size[id] = (size[id] + 1) % SIZES.length;
            if (b.id == 2) style[id] = (style[id] + 1) % 3;
            if (b.id == 3) mc.displayGuiScreen(new Menu(cosmetics));
            else initGui();
        }

        @Override
        public void drawScreen(int x, int y, float t) {
            drawDefaultBackground();
            drawCenteredString(fontRendererObj, NAMES[id], width / 2, 28, 0xFF000000 | rgb(id));
            super.drawScreen(x, y, t);
        }

        @Override
        public void onGuiClosed() { save(); }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
