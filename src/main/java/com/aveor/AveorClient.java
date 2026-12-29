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
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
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
        "Item Physics", "Dia Chestplate", "Flame Cape", "Star Cape", "Wings", "Cube Pet", "Chick Pet",
        "China Hat", "Halo", "Crown", "Demon Horns", "Bunny Ears", "Purple Cape", "Orbiting Stars",
        "Keystrokes", "Ping HUD", "Direction HUD", "Speed HUD", "Biome HUD", "Clock HUD", "Potion HUD",
        "Reach Display", "Coords Card", "Armor Durability", "Fireball Tracker", "Combo Display"};
    static final int FPS = 0, CPS = 1, XYZ = 2, NAME = 3, ARMOR = 4, SPRINT = 5, SNEAK = 6, CROSS = 7,
        BLOCK = 8, HIT = 9, TNT = 10, RAIN = 11, SNOW = 12, BRIGHT = 13, ZOOM = 14,
        PHYSICS = 15, CHEST = 16, CAPE1 = 17, CAPE2 = 18, WINGS = 19, CUBE = 20, CHICK = 21,
        CHINA = 22, HALO = 23, CROWN = 24, HORNS = 25, BUNNY = 26, PURPLE_CAPE = 27, STARS = 28,
        KEYS = 29, PING = 30, DIRECTION = 31, SPEED = 32, BIOME = 33, CLOCK = 34, POTIONS = 35,
        REACH = 36, COORD_CARD = 37, ARMOR_DURABILITY = 38, FIREBALL = 39, COMBO = 40;
    static final float[] SIZES = {1F, 1.25F, 1.5F, 2F, 0.75F};
    static final String[] COLOR_NAMES = {"White", "Red", "Green", "Blue", "Yellow", "Pink", "Aqua", "Orange", "Black", "Rainbow"};
    static final int[] size = new int[NAMES.length], style = new int[NAMES.length], font = new int[NAMES.length];
    static final String[] FONT_NAMES = {"Vanilla", "Aveor Bold"};
    static final int[] COLORS = {0xFFFFFF, 0xFF4444, 0x44FF66, 0x44AAFF, 0xFFDD33, 0xFF66DD, 0x33FFEE, 0xFF9922, 0x000000};
    static final boolean[] background = new boolean[NAMES.length];
    static final boolean[] on = new boolean[NAMES.length];
    static int sprintKeyCode = Keyboard.KEY_LCONTROL, zoomKeyCode = Keyboard.KEY_C;
    static boolean fpsBoost = false;
    private int savedParticleSetting = -1;
    static final int[] color = new int[NAMES.length];
    // Persisted screen-space positions for movable HUD widgets.
    static final int[] hudX = new int[NAMES.length], hudY = new int[NAMES.length];
    static final int[] MOD_IDS = {FPS,CPS,XYZ,NAME,ARMOR,SPRINT,SNEAK,CROSS,BLOCK,HIT,TNT,RAIN,SNOW,BRIGHT,ZOOM,PHYSICS,
        KEYS,PING,DIRECTION,SPEED,BIOME,CLOCK,POTIONS,REACH,COORD_CARD,ARMOR_DURABILITY,FIREBALL,COMBO};
    static final int[] COSMETIC_IDS = {CHEST,CAPE1,CAPE2,WINGS,CUBE,CHICK,CHINA,HALO,CROWN,HORNS,BUNNY,PURPLE_CAPE,STARS};
    static {
        hudX[FPS] = hudX[CPS] = hudX[XYZ] = hudX[SPRINT] = hudX[SNEAK] = 6;
        hudY[FPS] = 6; hudY[CPS] = 20; hudY[XYZ] = 34; hudY[SPRINT] = 48; hudY[SNEAK] = 62;
        hudX[NAME] = 6; hudY[NAME] = 6; hudX[ARMOR] = 6; hudY[ARMOR] = 190;
        for (int i = KEYS; i <= COMBO; i++) { hudX[i] = 6; hudY[i] = 76 + (i - KEYS) * 14; }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeyBinding menuKey = key("Open mod menu", Keyboard.KEY_RSHIFT);
    private final KeyBinding sprintKey = key("Toggle sprint", sprintKeyCode);
    private final KeyBinding sneakKey = key("Toggle sneak", Keyboard.KEY_B);
    private final KeyBinding zoomKey = key("Zoom (hold)", zoomKeyCode);
    private final KeyBinding perspectiveKey = key("Aveor Perspective", Keyboard.KEY_V);
    private final List<Long> left = new ArrayList<Long>(), right = new ArrayList<Long>();
    private boolean sprinting, sneaking, rained, brightApplied, zooming;
    private float oldGamma, oldFov;
    private long hitAt;
    private int comboCount = 0;
    private long lastComboHit = 0L;
    private int comboTargetId = -1;

    private static KeyBinding key(String name, int code) {
        KeyBinding k = new KeyBinding(name, code, "Aveor Client");
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        color[CHEST] = 6; color[CAPE1] = 1; color[CAPE2] = 3; color[CUBE] = 2; color[CHICK] = 4;
        color[CHINA] = 4; color[HALO] = 4; color[CROWN] = 4; color[HORNS] = 1; color[BUNNY] = 0;
        color[PURPLE_CAPE] = 5; color[STARS] = 4;
        for (int i = 0; i < on.length; i++) { on[i] = false; background[i] = true; }
        load();
        sprintKey.setKeyCode(sprintKeyCode); zoomKey.setKeyCode(zoomKeyCode); KeyBinding.resetKeyBindingArrayAndHash();
        Extras.install();
        MinecraftForge.EVENT_BUS.register(this);
    }

    static File file() { return new File(Minecraft.getMinecraft().mcDataDir, "config/aveorclient.properties"); }

    static void load() {
        try (InputStream in = new FileInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            sprintKeyCode = Integer.parseInt(p.getProperty("keySprint", "" + Keyboard.KEY_LCONTROL));
            fpsBoost = Boolean.parseBoolean(p.getProperty("fpsBoost", "false"));
            zoomKeyCode = Integer.parseInt(p.getProperty("keyZoom", "" + Keyboard.KEY_C));
            for (int i = 0; i < on.length; i++) {
                on[i] = Boolean.parseBoolean(p.getProperty("on" + i, "false"));
                color[i] = Integer.parseInt(p.getProperty("color" + i, "" + color[i])) % COLOR_NAMES.length;
                size[i] = Integer.parseInt(p.getProperty("size" + i, "0")) % SIZES.length;
                style[i] = Math.abs(Integer.parseInt(p.getProperty("style" + i, "0"))) % 3;
                background[i] = Boolean.parseBoolean(p.getProperty("background" + i, "true"));
                font[i] = Math.abs(Integer.parseInt(p.getProperty("font" + i, "0"))) % FONT_NAMES.length;
                hudX[i] = Integer.parseInt(p.getProperty("hudX" + i, "" + hudX[i]));
                hudY[i] = Integer.parseInt(p.getProperty("hudY" + i, "" + hudY[i]));
            }
        } catch (Exception ignored) { }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("keySprint", "" + sprintKeyCode);
        p.setProperty("fpsBoost", "" + fpsBoost);
        p.setProperty("keyZoom", "" + zoomKeyCode);
        for (int i = 0; i < on.length; i++) {
            p.setProperty("on" + i, "" + on[i]);
            p.setProperty("color" + i, "" + color[i]);
            p.setProperty("size" + i, "" + size[i]);
            p.setProperty("style" + i, "" + style[i]);
            p.setProperty("background" + i, "" + background[i]);
            p.setProperty("font" + i, "" + font[i]);
            p.setProperty("hudX" + i, "" + hudX[i]);
            p.setProperty("hudY" + i, "" + hudY[i]);
        }
        try { File f = file(); if (f.getParentFile() != null) f.getParentFile().mkdirs(); try (OutputStream out = new FileOutputStream(f)) { p.store(out, "Aveor Client"); } }
        catch (IOException ex) { ex.printStackTrace(); }
    }

    @SubscribeEvent
    public void openMainMenu(net.minecraftforge.client.event.GuiOpenEvent e) {
        if (e.gui instanceof GuiMainMenu && !(e.gui instanceof AveorMainMenu)) e.gui = new AveorMainMenu();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        if (menuKey.isPressed()) mc.displayGuiScreen(new Menu());
        while (sprintKey.isPressed()) sprinting = !sprinting;
        if (perspectiveKey.isPressed()) mc.gameSettings.thirdPersonView = mc.gameSettings.thirdPersonView == 0 ? 1 : 0;
        while (sneakKey.isPressed()) { sneaking = !sneaking; if (!sneaking) release(mc.gameSettings.keyBindSneak); }
        if (on[SPRINT] && sprinting && mc.currentScreen == null) {
            boolean moving = mc.gameSettings.keyBindForward.isKeyDown() || mc.gameSettings.keyBindBack.isKeyDown();
            mc.thePlayer.setSprinting(moving && !mc.thePlayer.isSneaking());
        } else if (mc.thePlayer.isSprinting()) mc.thePlayer.setSprinting(false);
        if (on[SNEAK] && sneaking && mc.currentScreen == null) hold(mc.gameSettings.keyBindSneak);

        // Lightweight client-side FPS mode: reduce particle load without changing world/gameplay state.
        if (fpsBoost) {
            if (savedParticleSetting < 0) savedParticleSetting = mc.gameSettings.particleSetting;
            mc.gameSettings.particleSetting = 2;
        } else if (savedParticleSetting >= 0) {
            mc.gameSettings.particleSetting = savedParticleSetting;
            savedParticleSetting = -1;
        }

        if (on[RAIN]) { mc.theWorld.setRainStrength(1F); rained = true; }
        else if (rained) { mc.theWorld.setRainStrength(0F); rained = false; }
        if (on[SNOW] && !mc.isGamePaused()) {
            Random r = mc.theWorld.rand;
            for (int i = 0; i < (int) (4 * SIZES[size[SNOW]]); i++)
                mc.theWorld.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, mc.thePlayer.posX + r.nextInt(24) - 12,
                    mc.thePlayer.posY + 2 + r.nextInt(6), mc.thePlayer.posZ + r.nextInt(24) - 12, 0, -0.1, 0);
        }
        if (on[BRIGHT]) {
            if (!brightApplied) { oldGamma = mc.gameSettings.gammaSetting; brightApplied = true; }
            mc.gameSettings.gammaSetting = 10F;
        } else if (brightApplied) { mc.gameSettings.gammaSetting = oldGamma; brightApplied = false; }

        boolean want = on[ZOOM] && zoomKey.isKeyDown() && mc.currentScreen == null;
        if (want && !zooming) { oldFov = mc.gameSettings.fovSetting; zooming = true; }
        if (zooming) {
            float target = want ? 30F / SIZES[size[ZOOM]] : oldFov;
            mc.gameSettings.fovSetting += (target - mc.gameSettings.fovSetting) * 0.28F;
            if (!want && Math.abs(mc.gameSettings.fovSetting - oldFov) < 0.35F) {
                mc.gameSettings.fovSetting = oldFov;
                zooming = false;
            }
        }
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
        if (background[mod]) Gui.drawRect(-2, -2, mc.fontRendererObj.getStringWidth(t) + 2, 9, 0x90000000);
        mc.fontRendererObj.drawString(t, 0, 0, 0xFF000000 | rgb(mod), font[mod] == 1);
        GlStateManager.popMatrix();
    }

    private int line(int mod) { return (int) (12 * SIZES[size[mod]]); }

    private void drawWidget(int id, String label) {
        text(label, hudX[id], hudY[id], id);
    }

    // Compact LabyMod-inspired WASD pad with a long spacebar; mouse buttons are intentionally omitted.
    private void drawKeystrokes() {
        int id = KEYS;
        float scale = SIZES[size[id]];
        int x = hudX[id], y = hudY[id];
        int keyW = 22, keyH = 20, gap = 3;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1F);
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_W), keyW, keyH, gap + keyW + gap, 0, "W", id);
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_A), keyW, keyH, 0, keyH + gap, "A", id);
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_S), keyW, keyH, keyW + gap, keyH + gap, "S", id);
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_D), keyW, keyH, (keyW + gap) * 2, keyH + gap, "D", id);
        boolean space = mc.gameSettings.keyBindJump.isKeyDown();
        int barW = keyW * 3 + gap * 2;
        int barY = (keyH + gap) * 2;
        Gui.drawRect(0, barY, barW, barY + 10, 0xFF8A8495);
        Gui.drawRect(1, barY + 1, barW - 1, barY + 9, space ? 0xFF9B5CF6 : 0xCC242131);
        Gui.drawRect(3, barY + 3, barW - 3, barY + 4, space ? 0xFFE4D4FF : 0xFF514B5D);
        GlStateManager.popMatrix();
    }

    private void drawKey(boolean pressed, int w, int h, int x, int y, String label, int id) {
        Gui.drawRect(x, y, x + w, y + h, pressed ? 0xFF9B5CF6 : 0xCC242131);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF6E55A6);
        mc.fontRendererObj.drawString(label, x + (w - mc.fontRendererObj.getStringWidth(label)) / 2,
            y + 6, 0xFFFFFFFF, true);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.showDebugInfo) return;
        int w = e.resolution.getScaledWidth(), h = e.resolution.getScaledHeight();
        if (on[FPS]) drawWidget(FPS, "FPS " + Minecraft.getDebugFPS());
        if (on[CPS]) drawWidget(CPS, "CPS : " + cps(left) + " : " + cps(right));
        if (on[XYZ]) drawWidget(XYZ, String.format("X: %.1f  Y: %.1f  Z: %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ));
        if (on[SPRINT] && sprinting) drawWidget(SPRINT, "[Sprinting]");
        if (on[SNEAK] && sneaking) drawWidget(SNEAK, "[Sneaking]");
        if (on[NAME]) drawWidget(NAME, mc.getSession().getUsername());
        if (on[KEYS]) drawKeystrokes();
        if (on[PING]) drawWidget(PING, "Ping: " + ping() + " ms");
        if (on[DIRECTION]) drawWidget(DIRECTION, "Facing: " + direction());
        if (on[SPEED]) drawWidget(SPEED, String.format("Speed: %.2f m/s", Math.sqrt(mc.thePlayer.motionX*mc.thePlayer.motionX + mc.thePlayer.motionZ*mc.thePlayer.motionZ) * 20));
        if (on[BIOME]) drawWidget(BIOME, "Biome: " + mc.theWorld.getBiomeGenForCoords(new BlockPos(mc.thePlayer)).biomeName);
        if (on[CLOCK]) drawWidget(CLOCK, new java.text.SimpleDateFormat("HH:mm:ss").format(new Date()));
        if (on[POTIONS]) {
            int py = 0;
            for (net.minecraft.potion.PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
                net.minecraft.potion.Potion potion = net.minecraft.potion.Potion.potionTypes[effect.getPotionID()];
                String label = (potion == null ? "Potion" : net.minecraft.util.StringUtils.stripControlCodes(potion.getName()))
                    + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "") + "  "
                    + net.minecraft.potion.Potion.getDurationString(effect);
                text(label, hudX[POTIONS], hudY[POTIONS] + py * line(POTIONS), POTIONS);
                py++;
            }
        }
        if (on[COMBO]) {
            if (System.currentTimeMillis() - lastComboHit > 2500L) comboCount = 0;
            drawWidget(COMBO, "Combo: " + comboCount);
        }
        if (on[FIREBALL]) {
            EntityFireball nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (Entity entity : mc.theWorld.loadedEntityList) {
                if (entity instanceof EntityFireball) {
                    double d = mc.thePlayer.getDistanceToEntity(entity);
                    if (d < nearestDistance) { nearestDistance = d; nearest = (EntityFireball) entity; }
                }
            }
            drawWidget(FIREBALL, nearest == null ? "Fireball: none" : String.format("Fireball: %.1fm", nearestDistance));
        }
        if (on[REACH]) { MovingObjectPosition hit = mc.objectMouseOver; if (hit != null && hit.hitVec != null) drawWidget(REACH, String.format("Reach: %.2f", mc.thePlayer.getPositionEyes(1F).distanceTo(hit.hitVec))); }
        if (on[COORD_CARD]) drawWidget(COORD_CARD, String.format("XYZ  %.1f / %.1f / %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ));
        if (on[ARMOR_DURABILITY]) { int dy = 0; for (ItemStack stack : mc.thePlayer.inventory.armorInventory) if (stack != null && stack.isItemStackDamageable()) { text(stack.getDisplayName() + " " + (stack.getMaxDamage()-stack.getItemDamage()) + "/" + stack.getMaxDamage(), hudX[ARMOR_DURABILITY], hudY[ARMOR_DURABILITY] + dy++ * line(ARMOR_DURABILITY), ARMOR_DURABILITY); } }
        if (on[ARMOR]) {
            int row = 0;
            for (ItemStack stack : mc.thePlayer.inventory.armorInventory) {
                if (stack != null && stack.isItemStackDamageable()) {
                    String label = stack.getDisplayName() + " " + (stack.getMaxDamage() - stack.getItemDamage());
                    text(label, hudX[ARMOR], hudY[ARMOR] + row * line(ARMOR), ARMOR);
                    row++;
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

    private int ping() {
        try { net.minecraft.client.network.NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID()); return info == null ? 0 : info.getResponseTime(); }
        catch (Exception ex) { return 0; }
    }
    private String direction() {
        float yaw = mc.thePlayer.rotationYaw % 360F; if (yaw < 0) yaw += 360F;
        String[] dirs = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
        return dirs[Math.round(yaw / 45F) % 8];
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
        if (on[FIREBALL] && mc.thePlayer != null && mc.theWorld != null) drawFireballTarget(e.partialTicks);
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

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (mc.thePlayer == null || mc.theWorld == null || event.entityLiving == null) return;
        if (event.source != null && event.source.getEntity() == mc.thePlayer) {
            int targetId = event.entityLiving.getEntityId();
            long now = System.currentTimeMillis();
            if (targetId != comboTargetId || now - lastComboHit > 2500L) comboCount = 0;
            comboTargetId = targetId;
            comboCount++;
            lastComboHit = now;
        }
    }

    private void drawFireballTarget(float partialTicks) {
        RenderManager rm = mc.getRenderManager();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityFireball)) continue;
            EntityFireball fireball = (EntityFireball) entity;
            Vec3 start = new Vec3(fireball.posX, fireball.posY, fireball.posZ);
            Vec3 end = start.addVector(fireball.motionX * 20.0D, fireball.motionY * 20.0D, fireball.motionZ * 20.0D);
            MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(start, end, false, true, false);
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) continue;
            BlockPos pos = hit.getBlockPos();
            Block block = mc.theWorld.getBlockState(pos).getBlock();
            block.setBlockBoundsBasedOnState(mc.theWorld, pos);
            AxisAlignedBB box = block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.025D, 0.025D, 0.025D).offset(
                -rm.viewerPosX, -rm.viewerPosY, -rm.viewerPosZ);
            double[][] corners = {{box.minX,box.minY,box.minZ},{box.maxX,box.minY,box.minZ},
                {box.maxX,box.maxY,box.minZ},{box.minX,box.maxY,box.minZ},
                {box.minX,box.minY,box.maxZ},{box.maxX,box.minY,box.maxZ},
                {box.maxX,box.maxY,box.maxZ},{box.minX,box.maxY,box.maxZ}};
            int[][] edges = {{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
            GlStateManager.pushMatrix();
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.disableDepth();
            GlStateManager.color(1F, 0.05F, 0.05F, 1F);
            GL11.glLineWidth(3F);
            GL11.glBegin(GL11.GL_LINES);
            for (int[] edge : edges) {
                double[] a = corners[edge[0]], b = corners[edge[1]];
                GL11.glVertex3d(a[0],a[1],a[2]); GL11.glVertex3d(b[0],b[1],b[2]);
            }
            GL11.glEnd();
            GL11.glLineWidth(1F);
            GlStateManager.enableDepth();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.color(1F,1F,1F,1F);
            GlStateManager.popMatrix();
        }
    }

    static String[] styles(int id) {
        if (id == CROSS) return new String[] {"Cross", "Dot", "Square"};
        if (id == HIT) return new String[] {"X", "Plus", "Square"};
        return new String[] {"Shadow", "Plain", "Boxed"};
    }

    class AveorMainMenu extends GuiScreen {
        @Override public void initGui() {
            buttonList.clear();
            int cx = width / 2, y = height / 2 - 12;
            buttonList.add(new GuiButton(0, cx - 100, y, 200, 20, "Singleplayer"));
            buttonList.add(new GuiButton(1, cx - 100, y + 25, 200, 20, "Multiplayer"));
            buttonList.add(new GuiButton(2, cx - 100, y + 50, 98, 20, "Options"));
            buttonList.add(new GuiButton(3, cx + 2, y + 50, 98, 20, "Quit"));
        }
        @Override protected void actionPerformed(GuiButton b) throws IOException {
            if (b.id == 0) mc.displayGuiScreen(new GuiSelectWorld(this));
            if (b.id == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            if (b.id == 2) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            if (b.id == 3) mc.shutdown();
        }
        @Override public void drawScreen(int mx, int my, float partial) {
            // Custom illustrated night-sky / mountain backdrop, drawn without external assets.
            drawGradientRect(0, 0, width, height, 0xFF100B24, 0xFF24113B);
            for (int i = 0; i < 90; i++) {
                int sx = (i * 127 + 31) % Math.max(1, width), sy = (i * 71 + 17) % Math.max(1, height / 2 + 30);
                drawRect(sx, sy, sx + (i % 7 == 0 ? 2 : 1), sy + (i % 7 == 0 ? 2 : 1), 0xFFDDD2FF);
            }
            drawRect(0, height - 90, width, height, 0xFF100D20);
            drawMountain(width / 2, height - 150, width + 80, height, 0xFF171329);
            drawMountain(width / 4, height - 95, width * 3 / 4, height, 0xFF0D0B19);
            drawCenteredString(fontRendererObj, "§lAVEOR CLIENT", width / 2, height / 2 - 92, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, "1.8.9  •  CLIENT", width / 2, height / 2 - 76, 0xFFD7C7F5);
            super.drawScreen(mx, my, partial);
        }
        private void drawMountain(int x1, int y1, int x2, int y2, int color) {
            GL11.glDisable(GL11.GL_TEXTURE_2D); GL11.glColor4f(((color >> 16) & 255)/255F, ((color >> 8) & 255)/255F, (color & 255)/255F, 1F);
            GL11.glBegin(GL11.GL_TRIANGLES); GL11.glVertex2f(x1, y1); GL11.glVertex2f(x1 - (x2-x1)/2F, y2); GL11.glVertex2f(x2, y2); GL11.glEnd();
            GL11.glEnable(GL11.GL_TEXTURE_2D); GlStateManager.color(1F,1F,1F,1F);
        }
        @Override public boolean doesGuiPauseGame() { return true; }
    }

    static class Menu extends GuiScreen {
        private final boolean cosmetics;
        private static final int PURPLE = 0xFF9B5CF6, PANEL = 0xE9161420, CARD = 0xFF242131;
        private static final int TILE_W = 178, TILE_H = 34, GAP = 7;
        private int scroll;
        Menu() { this(false); }
        Menu(boolean cosmetics) { this.cosmetics = cosmetics; }

        @Override public void initGui() { buttonList.clear(); scroll = Math.max(0, scroll); }
        private int[] ids() { return cosmetics ? COSMETIC_IDS : MOD_IDS; }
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
            drawCenteredString(fontRendererObj, cosmetics ? "§lAVEOR  /  COSMETICS" : "§lAVEOR CLIENT", width / 2, 17, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, cosmetics ? "13 CLIENT-SIDE COSMETICS  •  CLICK TO EQUIP" : "RIGHT SHIFT  •  MOD CONFIGURATION", width / 2, 31, 0xFFAAA3B8);
            int count = ids().length;
            for (int n = 0; n < count; n++) {
                int id = ids()[n], x = tileX(n), y = tileY(n);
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
            drawCenteredString(fontRendererObj, cosmetics ? "← Back to Mods" : "Move HUD  →", width / 2 - 72, height - 22, 0xFFD9C5FF);
            if (!cosmetics) drawCenteredString(fontRendererObj, "Cosmetics  →", width / 2 + 72, height - 22, 0xFFD9C5FF);
            super.drawScreen(mx, my, partial);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 0 && my >= height - 38) {
                if (cosmetics) {
                    if (mx < width / 2) mc.displayGuiScreen(new Menu(false));
                } else if (mx < width / 2) {
                    mc.displayGuiScreen(new HudEditor());
                } else {
                    mc.displayGuiScreen(new Menu(true));
                }
                return;
            }
            if (button == 0) {
                int count = ids().length;
                for (int n = 0; n < count; n++) {
                    int id = ids()[n], x = tileX(n), y = tileY(n);
                    if (y < top() || y + TILE_H > height - 32 || mx < x || mx >= x + TILE_W || my < y || my >= y + TILE_H) continue;
                    if (mx >= x + TILE_W - 25) mc.displayGuiScreen(new Options(id, cosmetics));
                    else {
                        on[id] = !on[id];
                        if (on[id] && (id == CAPE1 || id == CAPE2 || id == PURPLE_CAPE)) {
                            if (id != CAPE1) on[CAPE1] = false;
                            if (id != CAPE2) on[CAPE2] = false;
                            if (id != PURPLE_CAPE) on[PURPLE_CAPE] = false;
                        }
                        save();
                    }
                    return;
                }
            }
            super.mouseClicked(mx, my, button);
        }
        @Override public void handleMouseInput() throws IOException {
            super.handleMouseInput(); int wheel = org.lwjgl.input.Mouse.getEventDWheel();
            if (wheel != 0) scroll = Math.max(0, Math.min((ids().length + columns() - 1) / columns(), scroll + (wheel < 0 ? 1 : -1)));
        }
        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    class HudEditor extends GuiScreen {
        private int dragging = -1, grabX, grabY, selected = -1;
        private static final int[] EDITABLE = {FPS,CPS,XYZ,SPRINT,SNEAK,NAME,ARMOR,KEYS,PING,DIRECTION,SPEED,BIOME,CLOCK,POTIONS,REACH,COORD_CARD,ARMOR_DURABILITY,FIREBALL,COMBO};

        @Override public void drawScreen(int mx, int my, float partial) {
            drawDefaultBackground();
            drawRect(0, 0, width, height, 0x99080610);
            drawCenteredString(fontRendererObj, "MOVE HUD WIDGETS", width / 2, 14, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, "Click a widget to select • drag to move • ESC to save", width / 2, 28, 0xFFE2DDEC);
            for (int id : EDITABLE) {
                if (!on[id] && !(id == SPRINT && sprinting) && !(id == SNEAK && sneaking)) continue;
                String label = preview(id);
                int x = clamp(hudX[id], 0, Math.max(0, width - 40));
                int y = clamp(hudY[id], 42, Math.max(42, height - 48));
                int ww = Math.max(48, (int)(fontRendererObj.getStringWidth(label) * SIZES[size[id]]) + 12);
                int hh = Math.max(20, line(id) + 7);
                drawRect(x, y, x + ww, y + hh, 0xD9221D30);
                drawRect(x, y, x + 2, y + hh, 0xFF9B5CF6);
                fontRendererObj.drawString(label, x + 6, y + 6, 0xFFFFFFFF, true);
                if (id == selected) {
                    drawRect(x, y, x + ww, y + 1, 0xFFE0C7FF);
                    drawRect(x, y + hh - 1, x + ww, y + hh, 0xFFE0C7FF);
                    drawRect(x, y, x + 1, y + hh, 0xFFE0C7FF);
                    drawRect(x + ww - 1, y, x + ww, y + hh, 0xFFE0C7FF);
                }
            }
            if (selected >= 0) {
                String sizeText = "SIZE  " + SIZES[size[selected]] + "x";
                drawRect(width / 2 - 105, height - 34, width / 2 + 105, height - 8, 0xE9221D30);
                drawRect(width / 2 - 91, height - 30, width / 2 - 65, height - 12, 0xFF49365F);
                drawCenteredString(fontRendererObj, "-", width / 2 - 78, height - 26, 0xFFFFFFFF);
                drawCenteredString(fontRendererObj, sizeText, width / 2, height - 26, 0xFFE8D9FF);
                drawRect(width / 2 + 65, height - 30, width / 2 + 91, height - 12, 0xFF49365F);
                drawCenteredString(fontRendererObj, "+", width / 2 + 78, height - 26, 0xFFFFFFFF);
            } else {
                drawCenteredString(fontRendererObj, "Select a HUD item to change its size", width / 2, height - 20, 0xFFD9C5FF);
            }
            super.drawScreen(mx, my, partial);
        }
        private String preview(int id) {
            if (id == FPS) return "FPS " + Minecraft.getDebugFPS();
            if (id == CPS) return "CPS : 0 : 0";
            if (id == XYZ) return mc.thePlayer == null ? "X: 0 Y: 0 Z: 0" : String.format("X: %.1f  Y: %.1f  Z: %.1f", mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
            if (id == NAME) return mc.getSession().getUsername();
            if (id == ARMOR) return "Armor Status";
            if (id == KEYS) return "W A S D";
            if (id == PING) return "Ping: 42 ms";
            if (id == DIRECTION) return "Facing: North";
            if (id == SPEED) return "Speed: 0.00 m/s";
            if (id == BIOME) return "Biome: Plains";
            if (id == CLOCK) return "12:00:00";
            if (id == POTIONS) return "Potion Effects";
            if (id == REACH) return "Reach: 0.00";
            if (id == COORD_CARD) return "XYZ  0.0 / 0.0 / 0.0";
            if (id == ARMOR_DURABILITY) return "Armor Durability";
            if (id == FIREBALL) return "Fireball: 12.4m";
            if (id == COMBO) return "Combo: 4";
            if (id == SPRINT) return "[Sprinting]";
            return "[Sneaking]";
        }
        private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 0 && selected >= 0 && my >= height - 34 && my <= height - 8) {
                if (mx >= width / 2 - 91 && mx <= width / 2 - 65) size[selected] = Math.max(0, size[selected] - 1);
                if (mx >= width / 2 + 65 && mx <= width / 2 + 91) size[selected] = Math.min(SIZES.length - 1, size[selected] + 1);
                save(); return;
            }
            if (button == 0) {
                for (int id : EDITABLE) {
                    if (!on[id] && !(id == SPRINT && sprinting) && !(id == SNEAK && sneaking)) continue;
                    String label = preview(id);
                    int ww = Math.max(48, (int)(fontRendererObj.getStringWidth(label) * SIZES[size[id]]) + 12);
                    int hh = Math.max(20, line(id) + 7);
                    if (mx >= hudX[id] && mx <= hudX[id] + ww && my >= hudY[id] && my <= hudY[id] + hh) {
                        selected = id; dragging = id; grabX = mx - hudX[id]; grabY = my - hudY[id]; return;
                    }
                }
            }
            super.mouseClicked(mx, my, button);
        }
        @Override protected void mouseClickMove(int mx, int my, int button, long elapsed) {
            if (dragging >= 0 && button == 0) {
                hudX[dragging] = clamp(mx - grabX, 0, Math.max(0, width - 30));
                hudY[dragging] = clamp(my - grabY, 42, Math.max(42, height - 48));
            }
        }
        @Override protected void mouseReleased(int mx, int my, int state) { if (state == 0) dragging = -1; }
        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    static class Options extends GuiScreen {
        private final int id;
        private final boolean cosmetics;
        private boolean waitingForKey = false;

        Options(int id, boolean cosmetics) { this.id = id; this.cosmetics = cosmetics; }

        @Override
        public void initGui() {
            buttonList.clear();
            buttonList.add(new GuiButton(0, width / 2 - 100, 50, "Color: " + COLOR_NAMES[color[id]]));
            buttonList.add(new GuiButton(1, width / 2 - 100, 74, "Size / strength: " + SIZES[size[id]] + "x"));
            buttonList.add(new GuiButton(2, width / 2 - 100, 98, "Style: " + styles(id)[style[id]]));
            buttonList.add(new GuiButton(4, width / 2 - 100, 122, "Font: " + (font[id] == 0 ? "Vanilla" : "Aveor Font")));
            buttonList.add(new GuiButton(5, width / 2 - 100, 146, "HUD Background: " + (background[id] ? "ON" : "OFF")));
            if (id == SPRINT || id == ZOOM) buttonList.add(new GuiButton(6, width / 2 - 100, 170, "Keybind: " + Keyboard.getKeyName(id == SPRINT ? sprintKeyCode : zoomKeyCode)));
            buttonList.add(new GuiButton(7, width / 2 - 100, 194, "FPS Boost: " + (fpsBoost ? "ON" : "OFF")));
            buttonList.add(new GuiButton(3, width / 2 - 100, 222, "Done"));
        }

        @Override
        protected void actionPerformed(GuiButton b) {
            if (b.id == 0) color[id] = (color[id] + 1) % COLOR_NAMES.length;
            if (b.id == 1) size[id] = (size[id] + 1) % SIZES.length;
            if (b.id == 2) style[id] = (style[id] + 1) % 3;
            if (b.id == 4) font[id] = (font[id] + 1) % FONT_NAMES.length;
            if (b.id == 5) background[id] = !background[id];
            if (b.id == 6 && (id == SPRINT || id == ZOOM)) { waitingForKey = true; return; }
            if (b.id == 7) { fpsBoost = !fpsBoost; save(); }
            if (b.id == 3) mc.displayGuiScreen(new Menu(cosmetics));
            else initGui();
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (waitingForKey) {
                if (keyCode == Keyboard.KEY_ESCAPE) { waitingForKey = false; initGui(); return; }
                if (id == SPRINT) { sprintKeyCode = keyCode; sprintKey.setKeyCode(keyCode); }
                else if (id == ZOOM) { zoomKeyCode = keyCode; zoomKey.setKeyCode(keyCode); }
                KeyBinding.resetKeyBindingArrayAndHash(); waitingForKey = false; save(); initGui(); return;
            }
            super.keyTyped(typedChar, keyCode);
        }

        @Override
        public void drawScreen(int x, int y, float t) {
            // Purple night-sky options backdrop with a framed settings panel.
            drawGradientRect(0, 0, width, height, 0xFF090713, 0xFF211039);
            for (int i = 0; i < 72; i++) {
                int sx = (i * 97 + 31) % Math.max(1, width);
                int sy = (i * 53 + 17) % Math.max(1, height);
                int a = 110 + (i % 4) * 35;
                drawRect(sx, sy, sx + (i % 9 == 0 ? 2 : 1), sy + (i % 9 == 0 ? 2 : 1), (a << 24) | 0xDCCBFF);
            }
            int panelW = 250, panelX = width / 2 - panelW / 2;
            drawRect(panelX - 3, 8, panelX + panelW + 3, height - 8, 0xAA9B5CF6);
            drawRect(panelX, 11, panelX + panelW, height - 11, 0xE9110D20);
            drawRect(panelX, 11, panelX + panelW, 42, 0xFF35204F);
            drawCenteredString(fontRendererObj, "AVEOR CLIENT", width / 2, 17, 0xFFB98BFF);
            if (waitingForKey) drawCenteredString(fontRendererObj, "PRESS A KEY  (ESC TO CANCEL)", width / 2, 48, 0xFFFFD7FF);
            drawCenteredString(fontRendererObj, NAMES[id] + " OPTIONS", width / 2, 48, 0xFFE8D8FF);
            drawCenteredString(fontRendererObj, "COLOR  /  SIZE  /  STYLE  /  FONT", width / 2, height - 22, 0xFFBBAFCB);
            super.drawScreen(x, y, t);
        }

        @Override
        public void onGuiClosed() { save(); }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
