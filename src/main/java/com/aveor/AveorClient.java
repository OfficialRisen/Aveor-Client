package com.aveor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StringUtils;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * Aveor Client for Minecraft Forge 1.8.9.
 * Single-file client mod with animated, player-attached cosmetic layers.
 */
@Mod(modid = AveorClient.MODID, name = "Aveor Client", version = "1.7.0",
     clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class AveorClient {
    public static final String MODID = "aveorclient";

    private static final Minecraft MC = Minecraft.getMinecraft();
    private static final ResourceLocation ASTRAL_WINGS_TEXTURE = new ResourceLocation(MODID, "textures/cosmetics/astral_wings.png");
    private static final ResourceLocation ASTRAL_CAPE_TEXTURE = new ResourceLocation(MODID, "textures/cosmetics/astral_cape.png");

    static final String[] NAMES = {
        "FPS", "CPS", "XYZ Coords", "Name Tag", "Armor Status", "Toggle Sprint",
        "Toggle Sneak", "Crosshair", "Block Overlay", "Hit Marker", "TNT Timer",
        "Rain", "Snow", "Fullbright", "Zoom", "Item Physics", "Dia Chestplate",
        "Flame Cape", "Star Cape", "Wings", "Cube Pet", "Chick Pet", "China Hat",
        "Halo", "Crown", "Demon Horns", "Bunny Ears", "Purple Cape", "Orbiting Stars",
        "Keystrokes", "Ping HUD", "Direction HUD", "Speed HUD", "Biome HUD", "Clock HUD",
        "Potion HUD", "Reach Display", "Coords Card", "Armor Durability", "Fireball Tracker",
        "Combo Display"
    };

    static final int FPS = 0, CPS = 1, XYZ = 2, NAME = 3, ARMOR = 4, SPRINT = 5,
        SNEAK = 6, CROSS = 7, BLOCK = 8, HIT = 9, TNT = 10, RAIN = 11,
        SNOW = 12, BRIGHT = 13, ZOOM = 14, PHYSICS = 15, CHEST = 16,
        CAPE1 = 17, CAPE2 = 18, WINGS = 19, CUBE = 20, CHICK = 21,
        CHINA = 22, HALO = 23, CROWN = 24, HORNS = 25, BUNNY = 26,
        PURPLE_CAPE = 27, STARS = 28, KEYS = 29, PING = 30, DIRECTION = 31,
        SPEED = 32, BIOME = 33, CLOCK = 34, POTIONS = 35, REACH = 36,
        COORD_CARD = 37, ARMOR_DURABILITY = 38, FIREBALL = 39, COMBO = 40;

    static final float[] SIZES = {1F, 1.25F, 1.5F, 2F, 0.75F};
    static final String[] COLOR_NAMES = {"White", "Red", "Green", "Blue", "Yellow", "Pink", "Aqua", "Orange", "Black", "Rainbow", "Purple"};
    static final int[] COLORS = {0xFFFFFFFF, 0xFFFF4444, 0xFF44FF66, 0xFF44AAFF,
        0xFFFFDD33, 0xFFFF66DD, 0xFF33FFEE, 0xFFFF9922, 0xFF000000};
    static final String[] FONT_NAMES = {"Vanilla", "Aveor Bold"};

    static final int[] size = new int[NAMES.length];
    static final int[] style = new int[NAMES.length];
    static final int[] font = new int[NAMES.length];
    static final int[] color = new int[NAMES.length];
    static final int[] hudX = new int[NAMES.length];
    static final int[] hudY = new int[NAMES.length];
    static final boolean[] background = new boolean[NAMES.length];
    static final boolean[] on = new boolean[NAMES.length];

    static final int[] MOD_IDS = {FPS, CPS, XYZ, NAME, ARMOR, SPRINT, SNEAK, CROSS,
        BLOCK, HIT, TNT, RAIN, SNOW, BRIGHT, ZOOM, PHYSICS, KEYS, PING,
        DIRECTION, SPEED, BIOME, CLOCK, POTIONS, REACH, COORD_CARD,
        ARMOR_DURABILITY, FIREBALL, COMBO};
    static final int[] COSMETIC_IDS = {CHEST, CAPE1, CAPE2, WINGS, CUBE, CHICK,
        CHINA, HALO, CROWN, HORNS, BUNNY, PURPLE_CAPE, STARS};

    static int sprintKeyCode = Keyboard.KEY_LCONTROL;
    static int zoomKeyCode = Keyboard.KEY_C;
    static boolean fpsBoost = false;
    public static boolean hideBossBar = false;
    public static boolean lowFire = false;

    /** Client-side only emote playback (no chat command). */
    public static int activeEmote = -1;
    public static long emoteStartMs = 0L;
    public static final int EMOTE_DURATION_MS = 8000;
    /** Camera view to restore when the emote ends (0 first, 1 third, 2 front). */
    private static int emoteSavedPerspective = 0;
    private static boolean emoteForcedThirdPerson = false;
    public static final String[] EMOTE_LABELS = {
        "Wave", "Dance", "Cheer", "Laugh", "Cry", "Flex", "Point", "Shrug"
    };
    public static final String[] EMOTE_GLYPHS_GLOBAL = {
        "( waving )", "<(^_^)>", "\\o/", "xD", ";_;", "FLEX!", "--->", "shrug"
    };

    public static void playEmote(int id) {
        if (id < 0 || id >= EMOTE_LABELS.length) return;
        activeEmote = id;
        emoteStartMs = System.currentTimeMillis();
        // Switch to third person so you can see the emote (works on multiplayer too)
        try {
            if (!emoteForcedThirdPerson) {
                emoteSavedPerspective = MC.gameSettings.thirdPersonView;
                emoteForcedThirdPerson = true;
            }
            MC.gameSettings.thirdPersonView = 1;
        } catch (Throwable ignored) {}
        try {
            if (MC.thePlayer != null) {
                MC.thePlayer.addChatMessage(new ChatComponentText(
                    "\u00a7b[Aveor]\u00a7f Emote: \u00a7e" + EMOTE_LABELS[id]));
            }
        } catch (Throwable ignored) {}
    }

    /** End emote early and restore camera if needed. */
    public static void stopEmote() {
        activeEmote = -1;
        restoreEmoteCamera();
    }

    private static void restoreEmoteCamera() {
        if (!emoteForcedThirdPerson) return;
        try {
            MC.gameSettings.thirdPersonView = emoteSavedPerspective;
        } catch (Throwable ignored) {}
        emoteForcedThirdPerson = false;
    }

    public static boolean isEmotePlaying() {
        if (activeEmote < 0) {
            restoreEmoteCamera();
            return false;
        }
        if (System.currentTimeMillis() - emoteStartMs >= EMOTE_DURATION_MS) {
            activeEmote = -1;
            restoreEmoteCamera();
            return false;
        }
        return true;
    }

    public static float emoteProgress() {
        if (!isEmotePlaying()) return 0F;
        return (System.currentTimeMillis() - emoteStartMs) / (float) EMOTE_DURATION_MS;
    }

    private KeyBinding menuKey;
    private KeyBinding sprintKey;
    private KeyBinding sneakKey;
    private KeyBinding zoomKey;
    private KeyBinding perspectiveKey;
    private KeyBinding emoteKey;

    private boolean sprinting;
    private boolean sneaking;
    private boolean aveorAppliedSprint;
    private boolean aveorAppliedSneak;
    private boolean rained;
    private boolean brightApplied;
    private boolean zooming;
    private int savedParticleSetting = -1;
    private float oldGamma;
    private float oldFov;
    private long hitAt;
    private int comboCount;
    private long lastComboHit;
    private int comboTargetId = -1;

    private final List<Long> leftClicks = new ArrayList<Long>();
    private final List<Long> rightClicks = new ArrayList<Long>();

    static {
        for (int i = 0; i < NAMES.length; i++) {
            background[i] = true;
            hudX[i] = 8;
            hudY[i] = 8 + i * 13;
        }
        hudX[FPS] = hudX[CPS] = hudX[XYZ] = hudX[SPRINT] = hudX[SNEAK] = 8;
        hudY[FPS] = 8;
        hudY[CPS] = 22;
        hudY[XYZ] = 36;
        hudY[SPRINT] = 50;
        hudY[SNEAK] = 64;
        hudX[NAME] = 8;
        hudY[NAME] = 8;
        hudX[ARMOR] = 8;
        hudY[ARMOR] = 190;
        hudX[KEYS] = 8;
        hudY[KEYS] = 86;
        hudX[POTIONS] = 8;
        hudY[POTIONS] = 150;
        color[CHEST] = 6;
        color[CAPE1] = 1;
        color[CAPE2] = 3;
        color[CUBE] = 2;
        color[CHICK] = 4;
        color[CHINA] = 4;
        color[HALO] = 4;
        color[CROWN] = 4;
        color[HORNS] = 1;
        color[BUNNY] = 0;
        color[PURPLE_CAPE] = 10;
        color[WINGS] = 10;
        color[CUBE] = 10;
        color[HALO] = 10;
        color[STARS] = 10;
        color[CROWN] = 4;
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        menuKey = registerKey("Open Aveor Menu", Keyboard.KEY_RSHIFT);
        sprintKey = registerKey("Toggle Sprint", sprintKeyCode);
        sneakKey = registerKey("Toggle Sneak", Keyboard.KEY_N);
        emoteKey = registerKey("Open Emotes", Keyboard.KEY_B);
        zoomKey = registerKey("Zoom (hold)", zoomKeyCode);
        perspectiveKey = registerKey("Aveor Perspective", Keyboard.KEY_V);
        load();
        sprintKey.setKeyCode(sprintKeyCode);
        zoomKey.setKeyCode(zoomKeyCode);
        KeyBinding.resetKeyBindingArrayAndHash();
        MinecraftForge.EVENT_BUS.register(this);
        registerCosmeticLayers();
    }

    private void registerCosmeticLayers() {
        try {
            for (RenderPlayer renderer : MC.getRenderManager().getSkinMap().values()) {
                renderer.addLayer(new AveorCosmeticLayer(renderer));
            }
        } catch (Exception ex) {
            System.err.println("[Aveor] Could not register cosmetic render layers.");
            ex.printStackTrace();
        }
    }

    private KeyBinding registerKey(String name, int code) {
        KeyBinding binding = new KeyBinding(name, code, "Aveor Client");
        ClientRegistry.registerKeyBinding(binding);
        return binding;
    }

    static File file() {
        return new File(MC.mcDataDir, "config/aveorclient.properties");
    }

    static void load() {
        File config = file();
        if (!config.isFile()) {
            applyAstralPreset();
            return;
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(config)) {
            p.load(in);
            sprintKeyCode = Integer.parseInt(p.getProperty("keySprint", "" + Keyboard.KEY_LCONTROL));
            zoomKeyCode = Integer.parseInt(p.getProperty("keyZoom", "" + Keyboard.KEY_C));
            fpsBoost = Boolean.parseBoolean(p.getProperty("fpsBoost", "false"));
            hideBossBar = Boolean.parseBoolean(p.getProperty("hideBossBar", "false"));
            lowFire = Boolean.parseBoolean(p.getProperty("lowFire", "false"));
            for (int i = 0; i < on.length; i++) {
                on[i] = Boolean.parseBoolean(p.getProperty("on" + i, "false"));
                color[i] = Math.floorMod(Integer.parseInt(p.getProperty("color" + i, "" + color[i])), COLOR_NAMES.length);
                size[i] = Math.floorMod(Integer.parseInt(p.getProperty("size" + i, "0")), SIZES.length);
                style[i] = Math.floorMod(Integer.parseInt(p.getProperty("style" + i, "0")), 3);
                background[i] = Boolean.parseBoolean(p.getProperty("background" + i, "true"));
                font[i] = Math.floorMod(Integer.parseInt(p.getProperty("font" + i, "0")), FONT_NAMES.length);
                hudX[i] = Integer.parseInt(p.getProperty("hudX" + i, "" + hudX[i]));
                hudY[i] = Integer.parseInt(p.getProperty("hudY" + i, "" + hudY[i]));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }


    /** Equip the Aveor Astral signature cosmetic loadout. */
    static void applyAstralPreset() {
        on[CAPE1] = false;
        on[CAPE2] = false;
        on[WINGS] = true;
        on[HALO] = true;
        on[CROWN] = true;
        on[PURPLE_CAPE] = true;
        on[CUBE] = true;
        on[STARS] = true;
        on[CHICK] = false;
        on[CHINA] = false;
        on[HORNS] = false;
        on[BUNNY] = false;

        color[WINGS] = 10;
        color[HALO] = 10;
        color[CROWN] = 4;
        color[PURPLE_CAPE] = 10;
        color[CUBE] = 10;
        color[STARS] = 10;

        size[WINGS] = 1;
        size[HALO] = 0;
        size[CROWN] = 0;
        size[PURPLE_CAPE] = 1;
        size[CUBE] = 0;
        size[STARS] = 1;
        save();
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("keySprint", "" + sprintKeyCode);
        p.setProperty("keyZoom", "" + zoomKeyCode);
        p.setProperty("fpsBoost", "" + fpsBoost);
        p.setProperty("hideBossBar", "" + hideBossBar);
        p.setProperty("lowFire", "" + lowFire);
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
        File f = file();
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(f)) {
            p.store(out, "Aveor Client");
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    @SubscribeEvent
    public void openMainMenu(GuiOpenEvent event) {
        if (event.gui instanceof GuiMainMenu && !(event.gui instanceof AveorMainMenu)) {
            event.gui = new AveorMainMenu();
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (MC.thePlayer == null || MC.theWorld == null) {
            restoreTemporarySettings();
            return;
        }

        if (menuKey.isPressed() && MC.currentScreen == null) {
            MC.displayGuiScreen(new Menu(false));
        }
        if (emoteKey.isPressed() && MC.currentScreen == null) {
            MC.displayGuiScreen(new EmoteWheel());
        }

        // A single key press toggles once; avoid a per-tick while-loop.
        if (sprintKey.isPressed()) sprinting = !sprinting;
        if (sneakKey.isPressed()) {
            sneaking = !sneaking;
            if (!sneaking && aveorAppliedSneak) release(MC.gameSettings.keyBindSneak);
        }
        if (perspectiveKey.isPressed()) {
            MC.gameSettings.thirdPersonView = MC.gameSettings.thirdPersonView == 0 ? 1 : 0;
        }

        updateSprint();
        updateSneak();
        updateFpsBoost();
        updateWeather();
        updateBrightness();
        updateZoom();
        updateEmoteParticles();
        updateEmoteCamera();
    }

    /** Keep third-person while emoting; restore when done. */
    private void updateEmoteCamera() {
        if (isEmotePlaying()) {
            if (MC.gameSettings.thirdPersonView == 0) {
                MC.gameSettings.thirdPersonView = 1;
            }
        } else {
            restoreEmoteCamera();
        }
    }

    /** Lightweight particle flair while a client emote is playing. */
    private void updateEmoteParticles() {
        if (!isEmotePlaying() || MC.thePlayer == null || MC.theWorld == null) return;
        if (MC.thePlayer.ticksExisted % 3 != 0) return;
        double x = MC.thePlayer.posX;
        double y = MC.thePlayer.posY + MC.thePlayer.height + 0.35;
        double z = MC.thePlayer.posZ;
        int id = activeEmote;
        // Varied vanilla particles per emote (local only)
        EnumParticleTypes type = EnumParticleTypes.CRIT;
        if (id == 0) type = EnumParticleTypes.VILLAGER_HAPPY;      // wave
        else if (id == 1) type = EnumParticleTypes.NOTE;           // dance
        else if (id == 2) type = EnumParticleTypes.FIREWORKS_SPARK; // cheer
        else if (id == 3) type = EnumParticleTypes.VILLAGER_HAPPY;  // laugh
        else if (id == 4) type = EnumParticleTypes.WATER_SPLASH;    // cry
        else if (id == 5) type = EnumParticleTypes.CRIT_MAGIC;      // flex
        else if (id == 6) type = EnumParticleTypes.CRIT;            // point
        else if (id == 7) type = EnumParticleTypes.CLOUD;           // shrug
        for (int i = 0; i < 3; i++) {
            double ox = (MC.theWorld.rand.nextDouble() - 0.5) * 0.6;
            double oy = MC.theWorld.rand.nextDouble() * 0.35;
            double oz = (MC.theWorld.rand.nextDouble() - 0.5) * 0.6;
            MC.theWorld.spawnParticle(type, x + ox, y + oy, z + oz, 0, 0.02, 0);
        }
    }

    /**
     * Toggle Sprint only overrides sprint when it actually needs to apply it.
     * If vanilla sprint was already active, Aveor leaves it alone. It also
     * never clears vanilla sprint when the module is disabled.
     */
    private void updateSprint() {
        boolean movingForward = MC.gameSettings.keyBindForward.isKeyDown()
            && !MC.gameSettings.keyBindBack.isKeyDown();
        boolean enoughFood = MC.thePlayer.capabilities.isCreativeMode
            || MC.thePlayer.getFoodStats().getFoodLevel() > 6;
        boolean shouldSprint = on[SPRINT] && sprinting && MC.currentScreen == null
            && movingForward && !MC.thePlayer.isSneaking()
            && !MC.thePlayer.isUsingItem() && !MC.thePlayer.isRiding()
            && enoughFood;

        if (shouldSprint) {
            if (!MC.thePlayer.isSprinting()) {
                MC.thePlayer.setSprinting(true);
                aveorAppliedSprint = true;
            }
        } else if (aveorAppliedSprint) {
            MC.thePlayer.setSprinting(false);
            aveorAppliedSprint = false;
        }
    }

    private void updateSneak() {
        boolean shouldSneak = on[SNEAK] && sneaking && MC.currentScreen == null;
        if (shouldSneak) {
            hold(MC.gameSettings.keyBindSneak);
            aveorAppliedSneak = true;
        } else if (aveorAppliedSneak) {
            release(MC.gameSettings.keyBindSneak);
            aveorAppliedSneak = false;
        }
    }

    private void updateFpsBoost() {
        if (fpsBoost) {
            if (savedParticleSetting < 0) savedParticleSetting = MC.gameSettings.particleSetting;
            MC.gameSettings.particleSetting = 2;
        } else if (savedParticleSetting >= 0) {
            MC.gameSettings.particleSetting = savedParticleSetting;
            savedParticleSetting = -1;
        }
    }

    private void updateWeather() {
        if (on[RAIN]) {
            MC.theWorld.setRainStrength(1F);
            rained = true;
        } else if (rained) {
            MC.theWorld.setRainStrength(0F);
            rained = false;
        }
        if (on[SNOW] && !MC.isGamePaused()) {
            for (int i = 0; i < 4 * SIZES[size[SNOW]]; i++) {
                MC.theWorld.spawnParticle(EnumParticleTypes.SNOW_SHOVEL,
                    MC.thePlayer.posX + MC.theWorld.rand.nextInt(24) - 12,
                    MC.thePlayer.posY + 2 + MC.theWorld.rand.nextInt(6),
                    MC.thePlayer.posZ + MC.theWorld.rand.nextInt(24) - 12,
                    0, -0.1, 0);
            }
        }
    }

    private void updateBrightness() {
        if (on[BRIGHT]) {
            if (!brightApplied) {
                oldGamma = MC.gameSettings.gammaSetting;
                brightApplied = true;
            }
            MC.gameSettings.gammaSetting = 10F;
        } else if (brightApplied) {
            MC.gameSettings.gammaSetting = oldGamma;
            brightApplied = false;
        }
    }

    private void updateZoom() {
        boolean wantZoom = on[ZOOM] && zoomKey.isKeyDown() && MC.currentScreen == null;
        if (wantZoom && !zooming) {
            oldFov = MC.gameSettings.fovSetting;
            zooming = true;
        }
        if (zooming) {
            float target = wantZoom ? 30F / SIZES[size[ZOOM]] : oldFov;
            MC.gameSettings.fovSetting += (target - MC.gameSettings.fovSetting) * 0.28F;
            if (!wantZoom && Math.abs(MC.gameSettings.fovSetting - oldFov) < 0.35F) {
                MC.gameSettings.fovSetting = oldFov;
                zooming = false;
            }
        }
    }

    private void restoreTemporarySettings() {
        if (brightApplied) {
            MC.gameSettings.gammaSetting = oldGamma;
            brightApplied = false;
        }
        if (savedParticleSetting >= 0) {
            MC.gameSettings.particleSetting = savedParticleSetting;
            savedParticleSetting = -1;
        }
        if (zooming) {
            MC.gameSettings.fovSetting = oldFov;
            zooming = false;
        }
        if (aveorAppliedSneak) {
            release(MC.gameSettings.keyBindSneak);
            aveorAppliedSneak = false;
        }
        if (aveorAppliedSprint && MC.thePlayer != null) {
            MC.thePlayer.setSprinting(false);
            aveorAppliedSprint = false;
        }
    }

    private void hold(KeyBinding binding) {
        KeyBinding.setKeyBindState(binding.getKeyCode(), true);
    }

    private void release(KeyBinding binding) {
        KeyBinding.setKeyBindState(binding.getKeyCode(), false);
    }

    /** Always-on-screen emote banner (works in first person). */
    private void drawEmoteHud(int screenW, int screenH) {
        if (!isEmotePlaying()) return;
        int id = activeEmote;
        if (id < 0 || id >= EMOTE_LABELS.length) return;
        float progress = emoteProgress();
        float fade = progress < 0.1F ? progress / 0.1F
            : (progress > 0.85F ? (1F - progress) / 0.15F : 1F);
        if (fade <= 0.02F) return;

        String line1 = EMOTE_GLYPHS_GLOBAL[id];
        String line2 = EMOTE_LABELS[id];
        int w1 = MC.fontRendererObj.getStringWidth(line1);
        int w2 = MC.fontRendererObj.getStringWidth(line2);
        int boxW = Math.max(w1, w2) + 24;
        int boxH = 36;
        int x = (screenW - boxW) / 2;
        int y = screenH / 2 - 70;

        int alpha = Math.max(20, Math.min(200, (int)(fade * 180)));
        int bg = (alpha << 24) | 0x00101828;
        int border = (Math.min(255, alpha + 40) << 24) | 0x002B7FFF;
        Gui.drawRect(x, y, x + boxW, y + boxH, bg);
        Gui.drawRect(x, y, x + boxW, y + 1, border);
        Gui.drawRect(x, y + boxH - 1, x + boxW, y + boxH, border);

        int textAlpha = Math.max(30, Math.min(255, (int)(fade * 255)));
        int col = (textAlpha << 24) | 0x00FFFFFF;
        MC.fontRendererObj.drawString(line1, x + (boxW - w1) / 2, y + 8, col, true);
        MC.fontRendererObj.drawString(line2, x + (boxW - w2) / 2, y + 20, col, true);

        // progress bar
        int barW = (int)((boxW - 16) * (1F - progress));
        Gui.drawRect(x + 8, y + boxH - 5, x + 8 + Math.max(0, barW), y + boxH - 3, border);
    }

    static int rgb(int id) {
        if (color[id] >= 0 && color[id] < COLORS.length) return COLORS[color[id]];
        if (color[id] == 10) return 0xFF9B5CFF;
        return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 3000L) / 3000F, 0.8F, 1F);
    }

    @SubscribeEvent
    public void mouse(MouseEvent event) {
        if (!event.buttonstate) return;
        long now = System.currentTimeMillis();
        if (event.button == 0) leftClicks.add(now);
        if (event.button == 1) rightClicks.add(now);
    }

    private int cps(List<Long> clicks) {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.get(0) > 1000L) clicks.remove(0);
        return clicks.size();
    }

    private void text(String value, int x, int y, int id) {
        float scale = SIZES[size[id]];
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1F);
        int width = MC.fontRendererObj.getStringWidth(value);
        if (background[id]) Gui.drawRect(-2, -2, width + 2, 9, 0x90000000);
        MC.fontRendererObj.drawString(value, 0, 0, 0xFF000000 | rgb(id), font[id] == 1);
        GlStateManager.popMatrix();
    }

    private int line(int id) {
        return (int)(12F * SIZES[size[id]]);
    }

    private void drawWidget(int id, String value) {
        text(value, hudX[id], hudY[id], id);
    }

    @SubscribeEvent
    public void overlayOptions(RenderGameOverlayEvent.Pre event) {
        if (hideBossBar && event.type == RenderGameOverlayEvent.ElementType.BOSSHEALTH) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void crosshair(RenderGameOverlayEvent.Pre event) {
        if (!on[CROSS] || event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        event.setCanceled(true);
        int x = event.resolution.getScaledWidth() / 2;
        int y = event.resolution.getScaledHeight() / 2;
        int c = 0xFF000000 | rgb(CROSS);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(SIZES[size[CROSS]], SIZES[size[CROSS]], 1F);
        if (style[CROSS] == 1) {
            Gui.drawRect(-1, -1, 2, 2, c);
        } else if (style[CROSS] == 2) {
            drawSquare(4, c);
        } else {
            Gui.drawRect(-6, 0, -2, 1, c);
            Gui.drawRect(3, 0, 7, 1, c);
            Gui.drawRect(0, -6, 1, -2, c);
            Gui.drawRect(0, 3, 1, 7, c);
        }
        GlStateManager.popMatrix();
    }

    private void drawSquare(int radius, int c) {
        Gui.drawRect(-radius, -radius, radius + 1, -radius + 1, c);
        Gui.drawRect(-radius, radius, radius + 1, radius + 1, c);
        Gui.drawRect(-radius, -radius, -radius + 1, radius + 1, c);
        Gui.drawRect(radius, -radius, radius + 1, radius + 1, c);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || MC.thePlayer == null
                || MC.theWorld == null || MC.gameSettings.showDebugInfo) return;

        int screenW = event.resolution.getScaledWidth();
        int screenH = event.resolution.getScaledHeight();
        drawEmoteHud(screenW, screenH);
        if (on[FPS]) drawWidget(FPS, "FPS " + Minecraft.getDebugFPS());
        if (on[CPS]) drawWidget(CPS, "CPS  " + cps(leftClicks) + " / " + cps(rightClicks));
        if (on[XYZ]) drawWidget(XYZ, String.format(Locale.US, "X %.1f  Y %.1f  Z %.1f",
            MC.thePlayer.posX, MC.thePlayer.posY, MC.thePlayer.posZ));
        if (on[SPRINT] && sprinting) drawWidget(SPRINT, "[Sprinting]");
        if (on[SNEAK] && sneaking) drawWidget(SNEAK, "[Sneaking]");
        if (on[NAME]) drawWidget(NAME, MC.getSession().getUsername());
        if (on[KEYS]) drawKeystrokes();
        if (on[PING]) drawWidget(PING, "Ping " + ping() + " ms");
        if (on[DIRECTION]) drawWidget(DIRECTION, "Facing " + direction());
        if (on[SPEED]) {
            double speed = Math.sqrt(MC.thePlayer.motionX * MC.thePlayer.motionX
                + MC.thePlayer.motionZ * MC.thePlayer.motionZ) * 20D;
            drawWidget(SPEED, String.format(Locale.US, "Speed %.2f m/s", speed));
        }
        if (on[BIOME]) {
            drawWidget(BIOME, "Biome " + MC.theWorld.getBiomeGenForCoords(new BlockPos(MC.thePlayer)).biomeName);
        }
        if (on[CLOCK]) drawWidget(CLOCK, new SimpleDateFormat("HH:mm:ss").format(new Date()));
        if (on[POTIONS]) drawPotionHud();
        if (on[COORD_CARD]) {
            drawWidget(COORD_CARD, String.format(Locale.US, "XYZ %.1f / %.1f / %.1f",
                MC.thePlayer.posX, MC.thePlayer.posY, MC.thePlayer.posZ));
        }
        if (on[ARMOR]) drawArmorHud(ARMOR, false);
        if (on[ARMOR_DURABILITY]) drawArmorHud(ARMOR_DURABILITY, true);
        if (on[REACH]) {
            MovingObjectPosition hit = MC.objectMouseOver;
            if (hit != null && hit.hitVec != null) {
                drawWidget(REACH, String.format(Locale.US, "Reach %.2f",
                    MC.thePlayer.getPositionEyes(1F).distanceTo(hit.hitVec)));
            }
        }
        if (on[COMBO]) {
            if (System.currentTimeMillis() - lastComboHit > 2500L) comboCount = 0;
            drawWidget(COMBO, "Combo " + comboCount);
        }
        if (on[FIREBALL]) drawFireballHud();
        if (on[HIT] && System.currentTimeMillis() - hitAt < 250L) drawHitMarker(screenW, screenH);
    }

    private void drawArmorHud(int id, boolean durability) {
        int y = hudY[id];
        for (ItemStack stack : MC.thePlayer.inventory.armorInventory) {
            if (stack == null) continue;
            String value;
            if (durability && stack.isItemStackDamageable()) {
                value = stack.getDisplayName() + " " + (stack.getMaxDamage() - stack.getItemDamage())
                    + "/" + stack.getMaxDamage();
            } else if (!durability) {
                value = stack.getDisplayName();
            } else {
                continue;
            }
            text(value, hudX[id], y, id);
            y += line(id);
        }
    }

    private void drawPotionHud() {
        int y = hudY[POTIONS];
        for (PotionEffect effect : MC.thePlayer.getActivePotionEffects()) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == null) continue;
            // Hide vanilla Night Vision from Aveor's custom potion HUD only.
            // The Minecraft status effect itself is not removed or modified.
            if (potion == Potion.nightVision) continue;
            int icon = potion.getStatusIconIndex();
            String name = StringUtils.stripControlCodes(potion.getName());
            String amplifier = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            String duration = Potion.getDurationString(effect);
            int iconX = hudX[POTIONS];
            int iconY = y - 3;

            // Draw the vanilla 1.8.9 effect sprite when one exists. The custom bottle
            // below is a fallback for modded effects without a status-icon index.
            if (icon >= 0) {
                MC.getTextureManager().bindTexture(new ResourceLocation("textures/gui/container/inventory.png"));
                GlStateManager.enableTexture2D();
                GlStateManager.color(1F, 1F, 1F, 1F);
                int iconU = (icon % 8) * 18;
                int iconV = 198 + (icon / 8) * 18;
                Gui.drawModalRectWithCustomSizedTexture(iconX, iconY,
                    iconU, iconV, 18, 18, 256F, 256F);
            } else {
                drawPotionBottleIcon(iconX, iconY, potion.getLiquidColor());
            }
            text(name + amplifier + "  " + duration, hudX[POTIONS] + 21, y, POTIONS);
            y += line(POTIONS) + 5;
        }
    }

    /** Small vector potion-bottle fallback for effects without a vanilla sprite. */
    private void drawPotionBottleIcon(int x, int y, int liquidColor) {
        int liquid = 0xFF000000 | (liquidColor & 0xFFFFFF);
        Gui.drawRect(x + 2, y + 2, x + 16, y + 18, 0xAA111722);
        Gui.drawRect(x + 6, y + 1, x + 12, y + 5, 0xFFE4EAF2);
        Gui.drawRect(x + 7, y + 5, x + 11, y + 8, 0xFFB8C4D4);
        Gui.drawRect(x + 4, y + 8, x + 14, y + 17, 0xFFE3EAF4);
        Gui.drawRect(x + 5, y + 10, x + 13, y + 16, liquid);
        Gui.drawRect(x + 6, y + 9, x + 8, y + 14, 0x99FFFFFF);
        Gui.drawRect(x + 4, y + 16, x + 14, y + 18, 0xFF9CA9BA);
    }

    private void drawKeystrokes() {
        int x = hudX[KEYS];
        int y = hudY[KEYS];
        int keyW = 22;
        int keyH = 20;
        int gap = 3;
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_W), x + keyW + gap, y, keyW, keyH, "W");
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_A), x, y + keyH + gap, keyW, keyH, "A");
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_S), x + keyW + gap, y + keyH + gap, keyW, keyH, "S");
        drawKey(Keyboard.isKeyDown(Keyboard.KEY_D), x + (keyW + gap) * 2, y + keyH + gap, keyW, keyH, "D");
        int barW = keyW * 3 + gap * 2;
        int barY = y + (keyH + gap) * 2;
        Gui.drawRect(x, barY, x + barW, barY + 10,
            MC.gameSettings.keyBindJump.isKeyDown() ? 0xFF9B5CF6 : 0xCC242131);
    }

    private void drawKey(boolean pressed, int x, int y, int w, int h, String label) {
        Gui.drawRect(x, y, x + w, y + h, pressed ? 0xFF9B5CF6 : 0xCC242131);
        MC.fontRendererObj.drawString(label,
            x + (w - MC.fontRendererObj.getStringWidth(label)) / 2,
            y + 6, 0xFFFFFFFF, false);
    }

    private int ping() {
        try {
            NetworkPlayerInfo info = MC.getNetHandler().getPlayerInfo(MC.thePlayer.getUniqueID());
            return info == null ? 0 : info.getResponseTime();
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String direction() {
        float yaw = MC.thePlayer.rotationYaw % 360F;
        if (yaw < 0) yaw += 360F;
        String[] dirs = {"South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"};
        return dirs[Math.round(yaw / 45F) % 8];
    }

    private void drawFireballHud() {
        EntityFireball nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Object object : MC.theWorld.loadedEntityList) {
            if (object instanceof EntityFireball) {
                Entity entity = (Entity)object;
                double distance = MC.thePlayer.getDistanceToEntity(entity);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = (EntityFireball)object;
                }
            }
        }
        drawWidget(FIREBALL, nearest == null ? "Fireball: none" : String.format(Locale.US, "Fireball %.1fm", nearestDistance));
    }

    private void drawHitMarker(int width, int height) {
        int x = width / 2;
        int y = height / 2;
        int c = 0xFF000000 | rgb(HIT);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(SIZES[size[HIT]], SIZES[size[HIT]], 1F);
        if (style[HIT] == 2) {
            drawSquare(7, c);
        } else {
            if (style[HIT] == 1) GlStateManager.rotate(45F, 0F, 0F, 1F);
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Gui.drawRect(sx * i, sy * i, sx * i + 1, sy * i + 1, c);
                    }
                }
            }
        }
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (event.entityPlayer == MC.thePlayer) hitAt = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void livingHurt(LivingHurtEvent event) {
        if (MC.thePlayer == null || event.entityLiving == null || event.source == null) return;
        if (event.source.getEntity() == MC.thePlayer) {
            long now = System.currentTimeMillis();
            int target = event.entityLiving.getEntityId();
            if (target != comboTargetId || now - lastComboHit > 2500L) comboCount = 0;
            comboTargetId = target;
            comboCount++;
            lastComboHit = now;
        }
    }

    @SubscribeEvent
    public void blockHighlight(DrawBlockHighlightEvent event) {
        if (!on[BLOCK] || event.target == null
                || event.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        event.setCanceled(true);
        BlockPos pos = event.target.getBlockPos();
        Block block = MC.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(MC.theWorld, pos);
        Entity player = event.player;
        float partial = event.partialTicks;
        AxisAlignedBB box = block.getSelectedBoundingBox(MC.theWorld, pos)
            .expand(0.003D, 0.003D, 0.003D).offset(
                -(player.lastTickPosX + (player.posX - player.lastTickPosX) * partial),
                -(player.lastTickPosY + (player.posY - player.lastTickPosY) * partial),
                -(player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partial));
        int c = rgb(BLOCK);
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        GL11.glLineWidth(3F * SIZES[size[BLOCK]]);
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                GL11.glVertex3d(xs[0], ys[i], zs[j]); GL11.glVertex3d(xs[1], ys[i], zs[j]);
                GL11.glVertex3d(xs[i], ys[0], zs[j]); GL11.glVertex3d(xs[i], ys[1], zs[j]);
                GL11.glVertex3d(xs[i], ys[j], zs[0]); GL11.glVertex3d(xs[i], ys[j], zs[1]);
            }
        }
        GL11.glEnd();
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void renderWorld(RenderWorldLastEvent event) {
        if (MC.thePlayer == null || MC.theWorld == null) return;
        renderEmoteWorld(event.partialTicks);
        if (!on[TNT]) return;
        RenderManager renderManager = MC.getRenderManager();
        float partial = event.partialTicks;
        for (Object object : MC.theWorld.loadedEntityList) {
            if (!(object instanceof EntityTNTPrimed)) continue;
            EntityTNTPrimed tnt = (EntityTNTPrimed)object;
            String label = String.format(Locale.US, "%.1fs", Math.max(0, tnt.fuse - partial) / 20F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(
                tnt.lastTickPosX + (tnt.posX - tnt.lastTickPosX) * partial - renderManager.viewerPosX,
                tnt.lastTickPosY + (tnt.posY - tnt.lastTickPosY) * partial - renderManager.viewerPosY + 1.5D,
                tnt.lastTickPosZ + (tnt.posZ - tnt.lastTickPosZ) * partial - renderManager.viewerPosZ);
            GlStateManager.rotate(-renderManager.playerViewY, 0F, 1F, 0F);
            GlStateManager.rotate(renderManager.playerViewX, 1F, 0F, 0F);
            float scale = 0.03F * SIZES[size[TNT]];
            GlStateManager.scale(-scale, -scale, scale);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            MC.fontRendererObj.drawString(label, -MC.fontRendererObj.getStringWidth(label) / 2, 0, 0xFFFFFFFF, true);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }

    /** Floating emote label in the world above the local player. */
    private void renderEmoteWorld(float partial) {
        if (!isEmotePlaying()) return;
        int id = activeEmote;
        if (id < 0 || id >= EMOTE_LABELS.length) return;
        float progress = emoteProgress();
        float fade = progress < 0.1F ? progress / 0.1F
            : (progress > 0.85F ? (1F - progress) / 0.15F : 1F);
        if (fade <= 0.02F) return;

        RenderManager rm = MC.getRenderManager();
        double x = MC.thePlayer.lastTickPosX + (MC.thePlayer.posX - MC.thePlayer.lastTickPosX) * partial - rm.viewerPosX;
        double y = MC.thePlayer.lastTickPosY + (MC.thePlayer.posY - MC.thePlayer.lastTickPosY) * partial - rm.viewerPosY
            + MC.thePlayer.height + 0.55 + Math.sin((MC.thePlayer.ticksExisted + partial) * 0.2F) * 0.05;
        double z = MC.thePlayer.lastTickPosZ + (MC.thePlayer.posZ - MC.thePlayer.lastTickPosZ) * partial - rm.viewerPosZ;

        String glyph = EMOTE_GLYPHS_GLOBAL[id];
        String label = EMOTE_LABELS[id];
        int alpha = Math.max(20, Math.min(255, (int)(fade * 255)));
        int col = (alpha << 24) | 0x00FFFFFF;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-rm.playerViewY, 0F, 1F, 0F);
        GlStateManager.rotate(rm.playerViewX, 1F, 0F, 0F);
        float s = 0.025F;
        GlStateManager.scale(-s, -s, s);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        MC.fontRendererObj.drawString(glyph, -MC.fontRendererObj.getStringWidth(glyph) / 2, -10, col, true);
        MC.fontRendererObj.drawString(label, -MC.fontRendererObj.getStringWidth(label) / 2, 2, col, true);
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    static String[] styles(int id) {
        if (id == CROSS) return new String[] {"Cross", "Dot", "Square"};
        if (id == HIT) return new String[] {"X", "Plus", "Square"};
        return new String[] {"Default", "Compact", "Boxed"};
    }

    /**
     * Player-model layer for Aveor cosmetics. Layers are attached once to the
     * vanilla Steve/Alex renderers and animate from entity tick time, so they
     * do not allocate models or particles every frame.
     */
    private class AveorCosmeticLayer implements LayerRenderer<AbstractClientPlayer> {
        private final ModelPlayer model;

        AveorCosmeticLayer(RenderPlayer renderer) {
            this.model = renderer.getMainModel();
        }

        private void applyCosmeticScale(int id) {
            float cosmeticScale = SIZES[size[id]];
            GlStateManager.scale(cosmeticScale, cosmeticScale, cosmeticScale);
        }

        @Override
        public void doRenderLayer(AbstractClientPlayer player, float limbSwing,
                float limbSwingAmount, float partialTicks, float ageInTicks,
                float netHeadYaw, float headPitch, float scale) {
            // Personal cosmetics + client emotes: local player only.
            if (player != MC.thePlayer || player.isInvisible()) return;
            boolean playingEmote = AveorClient.isEmotePlaying();
            if (!anyCosmeticEnabled() && !playingEmote) return;

            float time = player.ticksExisted + partialTicks;
            float movement = Math.min(1F, (float)Math.sqrt(
                player.motionX * player.motionX + player.motionZ * player.motionZ) * 5F);
            float walk = (float)Math.sin(limbSwing * 0.65F) * limbSwingAmount;
            float bob = (float)Math.sin(time * 0.11F) * 0.025F;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.depthMask(true);
            GlStateManager.color(1F, 1F, 1F, 1F);

            if (on[CHEST]) {
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                applyCosmeticScale(CHEST);
                renderDiamondChestplate(time);
                GlStateManager.popMatrix();
            }

            if (on[CAPE1] || on[CAPE2] || on[PURPLE_CAPE]) {
                int capeId = on[PURPLE_CAPE] ? PURPLE_CAPE : (on[CAPE2] ? CAPE2 : CAPE1);
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                GlStateManager.translate(0F, -0.01F, 0.135F);
                applyCosmeticScale(capeId);
                renderCape(capeId, time, movement, walk);
                GlStateManager.popMatrix();
            }

            if (on[WINGS]) {
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                GlStateManager.translate(0F, 0.12F, 0.145F);
                applyCosmeticScale(WINGS);
                renderWings(time, movement, walk);
                GlStateManager.popMatrix();
            }

            if (on[CUBE]) {
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                GlStateManager.translate(0.48F, 0.12F + bob, 0.02F);
                applyCosmeticScale(CUBE);
                renderPet(true, time, movement);
                GlStateManager.popMatrix();
            }
            if (on[CHICK]) {
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                GlStateManager.translate(-0.48F, 0.12F + bob, 0.02F);
                applyCosmeticScale(CHICK);
                renderPet(false, time + 17F, movement);
                GlStateManager.popMatrix();
            }

            if (on[CHINA] || on[HALO] || on[CROWN] || on[HORNS] || on[BUNNY]) {
                GlStateManager.pushMatrix();
                model.bipedHead.postRender(scale);
                if (on[CHINA]) {
                    GlStateManager.pushMatrix(); applyCosmeticScale(CHINA); renderChinaHat(time); GlStateManager.popMatrix();
                }
                if (on[HALO]) {
                    GlStateManager.pushMatrix(); applyCosmeticScale(HALO); renderHalo(time); GlStateManager.popMatrix();
                }
                if (on[CROWN]) {
                    GlStateManager.pushMatrix(); applyCosmeticScale(CROWN); renderCrown(time); GlStateManager.popMatrix();
                }
                if (on[HORNS]) {
                    GlStateManager.pushMatrix(); applyCosmeticScale(HORNS); renderDemonHorns(time); GlStateManager.popMatrix();
                }
                if (on[BUNNY]) {
                    GlStateManager.pushMatrix(); applyCosmeticScale(BUNNY); renderBunnyEars(time); GlStateManager.popMatrix();
                }
                GlStateManager.popMatrix();
            }

            // Orbiting stars attach to the torso/waist rather than the head.
            if (on[STARS]) {
                GlStateManager.pushMatrix();
                model.bipedBody.postRender(scale);
                GlStateManager.translate(0F, 0.27F, 0.105F);
                applyCosmeticScale(STARS);
                renderOrbitingStars(time);
                GlStateManager.popMatrix();
            }

            // Client-side emote badge above the head (no chat).
            if (playingEmote) {
                renderClientEmote(time, scale);
            }

            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.popMatrix();
        }

        /** Floating glyph + ring above the local player while an emote plays. */
        private void renderClientEmote(float time, float scale) {
            int id = AveorClient.activeEmote;
            if (id < 0 || id >= AveorClient.EMOTE_LABELS.length) return;
            float progress = AveorClient.emoteProgress();
            float fade = progress < 0.15F ? progress / 0.15F
                : (progress > 0.8F ? (1F - progress) / 0.2F : 1F);
            float bob = (float)Math.sin(time * 0.25F) * 0.04F;
            float spin = time * 0.08F;

            GlStateManager.pushMatrix();
            model.bipedHead.postRender(scale);
            GlStateManager.translate(0F, -0.55F + bob, 0F);
            // face camera roughly
            RenderManager rm = MC.getRenderManager();
            GlStateManager.rotate(-rm.playerViewY, 0F, 1F, 0F);
            GlStateManager.rotate(rm.playerViewX, 1F, 0F, 0F);

            // soft ring
            int ringCol = 0xFF2B7FFF;
            if (id == 1) ringCol = 0xFFFF6AD5;      // dance
            else if (id == 2) ringCol = 0xFFFFD24A; // cheer
            else if (id == 4) ringCol = 0xFF6AB0FF; // cry
            else if (id == 5) ringCol = 0xFFFF8A3A; // flex
            glColor(ringCol, 0.55F * fade);
            GL11.glLineWidth(2F);
            GL11.glBegin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2D * i / 24 + spin;
                vertex((float)Math.cos(a) * 0.22F, (float)Math.sin(a) * 0.08F, 0F);
            }
            GL11.glEnd();
            GL11.glLineWidth(1F);

            // star / sparkles around ring
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * 2D * i / 6 + spin * 1.4;
                float sx = (float)Math.cos(a) * 0.28F;
                float sy = (float)Math.sin(a) * 0.10F;
                drawStar(sx, sy, 0.01F, 0.03F, ringCol, 0.85F * fade);
            }

            // glyph as billboard text (enable texture for font)
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            String glyph = AveorClient.EMOTE_GLYPHS_GLOBAL[id];
            String label = AveorClient.EMOTE_LABELS[id];
            int alpha = Math.max(8, Math.min(255, (int)(fade * 255)));
            int col = (alpha << 24) | 0x00FFFFFF;
            float textScale = 0.012F;
            GlStateManager.pushMatrix();
            GlStateManager.scale(-textScale, -textScale, textScale);
            MC.fontRendererObj.drawString(glyph,
                -MC.fontRendererObj.getStringWidth(glyph) / 2, -12, col, true);
            MC.fontRendererObj.drawString(label,
                -MC.fontRendererObj.getStringWidth(label) / 2, 2, col, true);
            GlStateManager.popMatrix();
            GlStateManager.disableTexture2D();

            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }

        private boolean anyCosmeticEnabled() {
            for (int id : COSMETIC_IDS) if (on[id]) return true;
            return false;
        }

        private int configuredColor(int id) {
            int selected = color[id];
            if (selected >= 0 && selected < COLORS.length) return COLORS[selected] & 0xFFFFFF;
            if (selected == 10) return 0x9B5CFF;
            float hue = (System.currentTimeMillis() % 7000L) / 7000F;
            return java.awt.Color.HSBtoRGB(hue, 0.82F, 1F) & 0xFFFFFF;
        }

        private void glColor(int rgb, float alpha) {
            GlStateManager.color(((rgb >> 16) & 255) / 255F,
                ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F, alpha);
        }

        private int shade(int rgb, float factor) {
            int r = Math.min(255, (int)(((rgb >> 16) & 255) * factor));
            int g = Math.min(255, (int)(((rgb >> 8) & 255) * factor));
            int b = Math.min(255, (int)((rgb & 255) * factor));
            return (r << 16) | (g << 8) | b;
        }

        private void vertex(float x, float y, float z) {
            GL11.glVertex3f(x, y, z);
        }

        private void vertex(double x, double y, double z) {
            GL11.glVertex3d(x, y, z);
        }

        private void quad(float[] a, float[] b, float[] c, float[] d, int rgb, float alpha) {
            glColor(rgb, alpha);
            GL11.glBegin(GL11.GL_QUADS);
            vertex(a[0], a[1], a[2]); vertex(b[0], b[1], b[2]);
            vertex(c[0], c[1], c[2]); vertex(d[0], d[1], d[2]);
            GL11.glEnd();
        }

        private void drawBox(float x1, float y1, float z1, float x2, float y2, float z2, int rgb) {
            int dark = shade(rgb, 0.62F);
            int light = shade(rgb, 1.22F);
            // Front / back / left / right / top / bottom faces with subtle face shading.
            glColor(rgb, 1F); GL11.glBegin(GL11.GL_QUADS);
            vertex(x1,y1,z1); vertex(x2,y1,z1); vertex(x2,y2,z1); vertex(x1,y2,z1);
            vertex(x2,y1,z2); vertex(x1,y1,z2); vertex(x1,y2,z2); vertex(x2,y2,z2);
            glColor(dark, 1F);
            vertex(x1,y1,z2); vertex(x1,y1,z1); vertex(x1,y2,z1); vertex(x1,y2,z2);
            vertex(x2,y1,z1); vertex(x2,y1,z2); vertex(x2,y2,z2); vertex(x2,y2,z1);
            glColor(light, 1F);
            vertex(x1,y1,z2); vertex(x2,y1,z2); vertex(x2,y1,z1); vertex(x1,y1,z1);
            glColor(dark, 1F);
            vertex(x1,y2,z1); vertex(x2,y2,z1); vertex(x2,y2,z2); vertex(x1,y2,z2);
            GL11.glEnd();
        }

        private void renderDiamondChestplate(float time) {
            int cyan = configuredColor(CHEST);
            int highlight = shade(cyan, 1.35F);
            int dark = shade(cyan, 0.52F);
            // Front breastplate and raised shoulder guards, fitted over the player torso.
            drawBox(-0.205F, 0.08F, -0.153F, 0.205F, 0.69F, -0.118F, cyan);
            drawBox(-0.265F, 0.045F, -0.145F, -0.175F, 0.245F, 0.015F, highlight);
            drawBox(0.175F, 0.045F, -0.145F, 0.265F, 0.245F, 0.015F, highlight);
            drawBox(-0.14F, 0.17F, -0.173F, 0.14F, 0.20F, -0.151F, highlight);
            drawBox(-0.13F, 0.52F, -0.174F, 0.13F, 0.555F, -0.151F, dark);
            // Animated center gem glint.
            float glint = 0.55F + 0.35F * (float)Math.sin(time * 0.12F);
            glColor(0xE8FFFF, glint);
            GL11.glBegin(GL11.GL_QUADS);
            vertex(0F,0.30F,-0.181F); vertex(0.055F,0.36F,-0.181F);
            vertex(0F,0.42F,-0.181F); vertex(-0.055F,0.36F,-0.181F);
            GL11.glEnd();
        }

        private void renderCape(int id, float time, float movement, float walk) {
            final int segments = 12;
            float[] sway = new float[segments + 1];
            for (int i = 0; i <= segments; i++) {
                float wave = (float)Math.sin(time * 0.085F + i * 0.34F);
                float walking = walk * 0.009F * i;
                sway[i] = wave * (0.010F + movement * 0.042F) + walking;
            }

            if (id == CAPE1) {
                renderFlameCape(time, sway, segments);
                return;
            }
            if (id == CAPE2) {
                renderStarCape(time, sway, segments);
                return;
            }

            // Purple / default cape (unchanged style)
            int base = configuredColor(id);
            int accent = 0xFFDCC2FF;
            int deep = shade(base, 0.48F);
            quad(new float[]{-0.265F,0.045F,0.008F}, new float[]{0.265F,0.045F,0.008F},
                 new float[]{0.265F,1.325F,0.015F}, new float[]{-0.265F,1.325F,0.015F}, deep, 0.98F);
            for (int i = 0; i < segments; i++) {
                float y0 = 0.05F + i * 0.105F;
                float y1 = y0 + 0.108F;
                float z0 = 0.017F + sway[i];
                float z1 = 0.017F + sway[i + 1];
                int band = (i % 3 == 0) ? shade(base, 1.12F) : base;
                quad(new float[]{-0.25F,y0,z0}, new float[]{0.25F,y0,z0},
                     new float[]{0.25F,y1,z1}, new float[]{-0.25F,y1,z1}, band, 1F);
                int hem = 0xFFBFA0FF;
                float hemY = y1 - 0.018F + (float)Math.sin(time * 0.12F + i) * 0.004F;
                quad(new float[]{-0.25F,hemY,z1+0.006F}, new float[]{0.25F,hemY,z1+0.006F},
                     new float[]{0.25F,y1+0.012F,z1+0.007F}, new float[]{-0.25F,y1+0.012F,z1+0.007F}, hem, 0.92F);
            }
            if (id == PURPLE_CAPE) renderAstralCapeTexture(sway);

            glColor(0xE8C7FF, 0.96F);
            GL11.glLineWidth(2F);
            for (int side = -1; side <= 1; side += 2) {
                GL11.glBegin(GL11.GL_LINE_STRIP);
                for (int i = 0; i <= segments; i++) {
                    float y = 0.05F + i * 0.105F;
                    vertex(side * 0.25F, y, 0.028F + sway[i]);
                }
                GL11.glEnd();
            }
            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= segments; i++) {
                float y = 0.10F + i * 0.092F;
                vertex(0F, y, 0.030F + sway[Math.min(segments, i)]);
            }
            GL11.glEnd();
            GL11.glLineWidth(1F);

            for (int i = 0; i < 7; i++) {
                float sx = (i % 2 == 0 ? -0.13F : 0.13F);
                float sy = 0.16F + i * 0.15F;
                float z = 0.035F + sway[Math.min(segments, i + 1)];
                drawStar(sx, sy, z, 0.027F, 0xF4E4FF, 0.95F);
            }
        }

        /** Charcoal cape with rising flames and a central blaze face icon. */
        private void renderFlameCape(float time, float[] sway, int segments) {
            int charcoal = 0xFF1A1210;
            int soot = 0xFF2A1814;
            int ember = 0xFFFF6A1A;
            int flame = 0xFFFF9A2E;
            int tip = 0xFFFFE08A;
            int deepRed = 0xFFC42810;

            // Dark body
            quad(new float[]{-0.27F,0.04F,0.006F}, new float[]{0.27F,0.04F,0.006F},
                 new float[]{0.27F,1.33F,0.012F}, new float[]{-0.27F,1.33F,0.012F}, charcoal, 0.98F);
            for (int i = 0; i < segments; i++) {
                float y0 = 0.05F + i * 0.105F;
                float y1 = y0 + 0.108F;
                float z0 = 0.016F + sway[i];
                float z1 = 0.016F + sway[i + 1];
                int band = (i % 2 == 0) ? soot : charcoal;
                quad(new float[]{-0.255F,y0,z0}, new float[]{0.255F,y0,z0},
                     new float[]{0.255F,y1,z1}, new float[]{-0.255F,y1,z1}, band, 1F);

                // Multi-layer flame tongues along the lower half
                if (i >= 5) {
                    float flicker = (float)Math.sin(time * 0.22F + i * 0.9F);
                    float rise = 0.04F + 0.035F * (0.55F + 0.45F * flicker);
                    float zf = z1 + 0.014F;
                    // deep red base
                    quad(new float[]{-0.22F,y1-0.08F,zf}, new float[]{0.22F,y1-0.08F,zf},
                         new float[]{0.18F,y1+rise*0.55F,zf+0.004F}, new float[]{-0.18F,y1+rise*0.55F,zf+0.004F},
                         deepRed, 0.88F);
                    // orange body
                    float ox = 0.14F + 0.02F * (float)Math.sin(time * 0.31F + i);
                    quad(new float[]{-ox,y1-0.05F,zf+0.003F}, new float[]{ox,y1-0.05F,zf+0.003F},
                         new float[]{ox*0.7F,y1+rise,zf+0.007F}, new float[]{-ox*0.7F,y1+rise,zf+0.007F},
                         flame, 0.9F);
                    // yellow tips
                    float tx = 0.07F;
                    quad(new float[]{-tx,y1+0.01F,zf+0.006F}, new float[]{tx,y1+0.01F,zf+0.006F},
                         new float[]{tx*0.4F,y1+rise*1.15F,zf+0.01F}, new float[]{-tx*0.4F,y1+rise*1.15F,zf+0.01F},
                         tip, 0.85F);
                }
            }

            // Ember edge piping
            glColor(ember, 0.9F);
            GL11.glLineWidth(2.2F);
            for (int side = -1; side <= 1; side += 2) {
                GL11.glBegin(GL11.GL_LINE_STRIP);
                for (int i = 0; i <= segments; i++) {
                    float y = 0.05F + i * 0.105F;
                    vertex(side * 0.255F, y, 0.028F + sway[i]);
                }
                GL11.glEnd();
            }
            GL11.glLineWidth(1F);

            // Central blaze face icon
            drawBlazeIcon(0F, 0.55F, 0.04F + sway[5], time);
        }

        /** Night-sky cape with crescent moon and twinkling stars. */
        private void renderStarCape(float time, float[] sway, int segments) {
            int night = 0xFF0B1224;
            int deep = 0xFF152038;
            int mid = 0xFF1C2A4A;
            int moon = 0xFFF0F4FF;
            int moonGlow = 0xFFA8C4FF;
            int starBright = 0xFFFFF8E7;
            int starSoft = 0xFFC8D8FF;

            // Night underlayer
            quad(new float[]{-0.27F,0.04F,0.006F}, new float[]{0.27F,0.04F,0.006F},
                 new float[]{0.27F,1.33F,0.012F}, new float[]{-0.27F,1.33F,0.012F}, night, 0.98F);
            for (int i = 0; i < segments; i++) {
                float y0 = 0.05F + i * 0.105F;
                float y1 = y0 + 0.108F;
                float z0 = 0.016F + sway[i];
                float z1 = 0.016F + sway[i + 1];
                // subtle vertical gradient: deeper near top, slightly lighter lower
                int band = (i < 4) ? night : (i < 8 ? deep : mid);
                quad(new float[]{-0.255F,y0,z0}, new float[]{0.255F,y0,z0},
                     new float[]{0.255F,y1,z1}, new float[]{-0.255F,y1,z1}, band, 1F);
            }

            // Soft border
            glColor(0xFF3A4A70, 0.85F);
            GL11.glLineWidth(1.8F);
            for (int side = -1; side <= 1; side += 2) {
                GL11.glBegin(GL11.GL_LINE_STRIP);
                for (int i = 0; i <= segments; i++) {
                    float y = 0.05F + i * 0.105F;
                    vertex(side * 0.255F, y, 0.027F + sway[i]);
                }
                GL11.glEnd();
            }
            GL11.glLineWidth(1F);

            // Crescent moon (upper-left area of cape)
            float mz = 0.038F + sway[3];
            drawCrescentMoon(-0.09F, 0.32F, mz, 0.085F, moon, moonGlow, time);

            // Scattered stars of mixed sizes (fixed positions so they feel painted on)
            float[][] stars = {
                {0.12F, 0.22F, 0.018F},
                {-0.16F, 0.48F, 0.014F},
                {0.08F, 0.55F, 0.022F},
                {-0.05F, 0.70F, 0.012F},
                {0.16F, 0.78F, 0.016F},
                {-0.14F, 0.92F, 0.011F},
                {0.04F, 1.02F, 0.019F},
                {-0.18F, 1.12F, 0.013F},
                {0.14F, 1.18F, 0.015F},
                {0.00F, 0.40F, 0.010F},
                {-0.10F, 0.62F, 0.009F},
                {0.18F, 0.95F, 0.011F}
            };
            for (int i = 0; i < stars.length; i++) {
                float sx = stars[i][0];
                float sy = stars[i][1];
                int si = Math.min(segments, Math.max(0, (int)((sy - 0.05F) / 0.105F)));
                float sz = 0.036F + sway[si];
                float pulse = 0.75F + 0.25F * (float)Math.sin(time * 0.18F + i * 1.7F);
                int col = (i % 3 == 0) ? starBright : starSoft;
                drawStar(sx, sy, sz, stars[i][2] * pulse, col, 0.95F);
            }
        }

        /** Simple blaze-style face: round head, two eyes, smile, with a warm glow. */
        private void drawBlazeIcon(float x, float y, float z, float time) {
            float pulse = 0.92F + 0.08F * (float)Math.sin(time * 0.25F);
            // outer glow disc
            drawDisc(x, y, z - 0.002F, 0.11F, 0xFFFF6A20, 0.35F * pulse, 20);
            // head
            drawDisc(x, y, z, 0.085F, 0xFFFFB84A, 0.95F, 20);
            // inner face plate
            drawDisc(x, y, z + 0.004F, 0.068F, 0xFFFFD080, 1F, 18);
            // eyes (dark)
            float eyeY = y - 0.018F;
            drawDisc(x - 0.028F, eyeY, z + 0.008F, 0.014F, 0xFF2A1208, 1F, 10);
            drawDisc(x + 0.028F, eyeY, z + 0.008F, 0.014F, 0xFF2A1208, 1F, 10);
            // eye highlights
            drawDisc(x - 0.024F, eyeY - 0.004F, z + 0.01F, 0.005F, 0xFFFFF0C0, 0.9F, 8);
            drawDisc(x + 0.032F, eyeY - 0.004F, z + 0.01F, 0.005F, 0xFFFFF0C0, 0.9F, 8);
            // smile arc (simple quads approximating a curve)
            float smileY = y + 0.028F;
            for (int i = -3; i <= 3; i++) {
                float t = i / 3F;
                float sx = x + t * 0.038F;
                float sy = smileY + t * t * 0.012F;
                drawDisc(sx, sy, z + 0.008F, 0.007F, 0xFF3A1808, 1F, 8);
            }
            // small flame tufts above the head
            float tuft = 0.02F + 0.01F * (float)Math.sin(time * 0.35F);
            quad(new float[]{x-0.03F,y-0.09F,z}, new float[]{x+0.03F,y-0.09F,z},
                 new float[]{x+0.012F,y-0.09F-tuft-0.03F,z+0.002F}, new float[]{x-0.012F,y-0.09F-tuft-0.03F,z+0.002F},
                 0xFFFF8A30, 0.9F);
            quad(new float[]{x-0.015F,y-0.09F-0.01F,z+0.001F}, new float[]{x+0.015F,y-0.09F-0.01F,z+0.001F},
                 new float[]{x+0.005F,y-0.09F-tuft-0.05F,z+0.003F}, new float[]{x-0.005F,y-0.09F-tuft-0.05F,z+0.003F},
                 0xFFFFE090, 0.85F);
        }

        /** Crescent moon drawn as two overlapping discs (moon minus cutout). */
        private void drawCrescentMoon(float x, float y, float z, float radius, int moonRgb, int glowRgb, float time) {
            float pulse = 0.9F + 0.1F * (float)Math.sin(time * 0.12F);
            drawDisc(x, y, z - 0.003F, radius * 1.35F, glowRgb, 0.28F * pulse, 24);
            drawDisc(x, y, z, radius, moonRgb, 0.98F, 24);
            // cutout shifted to form crescent
            drawDisc(x + radius * 0.38F, y - radius * 0.08F, z + 0.002F, radius * 0.78F, 0xFF0B1224, 1F, 24);
        }

        private void drawDisc(float x, float y, float z, float radius, int rgb, float alpha, int slices) {
            glColor(rgb, alpha);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            vertex(x, y, z);
            for (int i = 0; i <= slices; i++) {
                double a = Math.PI * 2D * i / slices;
                vertex(x + (float)Math.cos(a) * radius, y + (float)Math.sin(a) * radius, z);
            }
            GL11.glEnd();
        }

        private void renderAstralCapeTexture(float[] sway) {
            MC.getTextureManager().bindTexture(ASTRAL_CAPE_TEXTURE);
            GlStateManager.enableTexture2D();
            GlStateManager.color(1F, 1F, 1F, 1F);
            final int rows = 12;
            final int columns = 4;
            for (int row = 0; row < rows; row++) {
                float v0 = row / (float)rows;
                float v1 = (row + 1) / (float)rows;
                float y0 = 0.05F + row * 0.105F;
                float y1 = y0 + 0.105F;
                float z0 = 0.045F + sway[row];
                float z1 = 0.045F + sway[row + 1];
                for (int col = 0; col < columns; col++) {
                    float u0 = col / (float)columns;
                    float u1 = (col + 1) / (float)columns;
                    float x0 = -0.25F + col * (0.50F / columns);
                    float x1 = x0 + (0.50F / columns);
                    GL11.glBegin(GL11.GL_QUADS);
                    GL11.glTexCoord2f(u0, v0); vertex(x0, y0, z0);
                    GL11.glTexCoord2f(u1, v0); vertex(x1, y0, z0);
                    GL11.glTexCoord2f(u1, v1); vertex(x1, y1, z1);
                    GL11.glTexCoord2f(u0, v1); vertex(x0, y1, z1);
                    GL11.glEnd();
                }
            }
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.disableTexture2D();
        }

        private void renderWings(float time, float movement, float walk) {
            float flap = (float)Math.sin(time * 0.105F + walk * 1.2F) * (8F + movement * 12F);
            int main = configuredColor(WINGS);
            int edge = shade(main, 1.38F);
            int shadow = shade(main, 0.48F);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.rotate(side * (7F + flap), 0F, 0F, 1F);
                GlStateManager.translate(side * 0.055F, 0.015F, 0F);

                // Broad upper wing membrane, behind individual feathers.
                quad(new float[]{side*0.045F,0.02F,-0.008F},
                     new float[]{side*0.57F,-0.055F,0.008F},
                     new float[]{side*0.61F,-0.34F,0.006F},
                     new float[]{side*0.06F,-0.31F,-0.006F}, shadow, 0.88F);

                // Long outer flight feathers.
                for (int feather = 0; feather < 8; feather++) {
                    float t = feather / 7F;
                    float sx = side * (0.10F + t * 0.29F);
                    float ex = side * (0.24F + t * 0.37F);
                    float sy = -0.075F - t * 0.095F;
                    float ey = -0.24F - t * 0.22F;
                    float tip = (float)Math.sin(time * 0.09F + feather * 0.5F) * 0.008F;
                    int featherColor = (feather % 3 == 0) ? edge : main;
                    quad(new float[]{sx,sy,0.025F},
                         new float[]{ex,sy-0.035F,0.030F},
                         new float[]{ex+side*0.025F,ey+tip,0.032F},
                         new float[]{sx-side*0.020F,ey+0.065F+tip,0.027F},
                         featherColor, 0.98F);
                    // Feather shaft highlight.
                    glColor(shade(featherColor,1.25F),0.78F);
                    GL11.glBegin(GL11.GL_LINE_STRIP);
                    vertex(sx,sy,0.036F);
                    vertex((sx+ex)*0.5F, (sy+ey)*0.5F,0.039F);
                    vertex(ex+side*0.025F,ey+tip,0.036F);
                    GL11.glEnd();
                }

                // Short inner down-feathers create a layered angel-wing silhouette.
                for (int feather = 0; feather < 5; feather++) {
                    float sx = side * (0.08F + feather * 0.045F);
                    float ex = side * (0.18F + feather * 0.052F);
                    float sy = -0.10F - feather * 0.035F;
                    float ey = -0.29F - feather * 0.026F;
                    quad(new float[]{sx,sy,0.043F}, new float[]{ex,sy-0.02F,0.046F},
                         new float[]{ex+side*0.018F,ey,0.044F},
                         new float[]{sx-side*0.012F,ey+0.035F,0.042F},
                         feather % 2 == 0 ? 0xFFD8C1FF : edge, 0.98F);
                }

                // Bright leading edge and tip glints.
                glColor(edge,0.98F);
                GL11.glLineWidth(2F);
                GL11.glBegin(GL11.GL_LINE_STRIP);
                vertex(side*0.045F,0.02F,0.05F);
                vertex(side*0.28F,-0.015F,0.05F);
                vertex(side*0.57F,-0.055F,0.05F);
                vertex(side*0.61F,-0.34F,0.05F);
                GL11.glEnd();
                GL11.glLineWidth(1F);
                drawStar(side*0.58F,-0.34F,0.056F,0.035F,0xFFF0E4FF,0.92F);
                GlStateManager.popMatrix();
            }
            renderAstralWingTexture(time, movement);
        }

        private void renderAstralWingTexture(float time, float movement) {
            MC.getTextureManager().bindTexture(ASTRAL_WINGS_TEXTURE);
            GlStateManager.enableTexture2D();
            GlStateManager.color(1F, 1F, 1F, 0.98F);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.rotate(side * (7F + (float)Math.sin(time * 0.105F) * (8F + movement * 8F)), 0F, 0F, 1F);
                GlStateManager.scale(side, 1F, 1F);
                GL11.glBegin(GL11.GL_QUADS);
                GL11.glTexCoord2f(0F, 0F); vertex(0.015F, 0.13F, 0.078F);
                GL11.glTexCoord2f(1F, 0F); vertex(0.69F, 0.13F, 0.078F);
                GL11.glTexCoord2f(1F, 1F); vertex(0.69F, -0.48F, 0.078F);
                GL11.glTexCoord2f(0F, 1F); vertex(0.015F, -0.48F, 0.078F);
                GL11.glEnd();
                GlStateManager.popMatrix();
            }
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.disableTexture2D();
        }

        private void renderPet(boolean cube, float time, float movement) {
            float bob = (float)Math.sin(time * 0.12F) * 0.045F;
            GlStateManager.translate(0F, bob, 0F);
            GlStateManager.rotate((float)Math.sin(time * 0.045F) * 8F, 0F, 1F, 0F);
            if (cube) {
                int c = configuredColor(CUBE);
                drawBox(-0.13F,-0.11F,-0.12F,0.13F,0.14F,0.12F,c);
                drawBox(-0.095F,-0.045F,-0.137F,-0.055F,-0.005F,-0.125F,0x17121F);
                drawBox(0.055F,-0.045F,-0.137F,0.095F,-0.005F,-0.125F,0x17121F);
                drawBox(-0.045F,0.045F,-0.142F,0.045F,0.065F,-0.125F,0xEAFBFF);
                drawBox(-0.17F,0.12F,-0.05F,0.17F,0.15F,0.05F,shade(c,1.3F));
                glColor(0xDCCBFF, 0.95F);
                drawRing(0.01F, 0F, 0F, 0.205F, 0.009F, shade(c,1.35F), 32);
                GlStateManager.pushMatrix();
                GlStateManager.rotate((float)(time * -2.2F), 0F, 0F, 1F);
                drawRing(0.02F, 0F, 0F, 0.235F, 0.006F, 0xDCCBFF, 32);
                GlStateManager.popMatrix();
                drawStar(0F,0.205F,0F,0.035F,0xFFFFFF,0.96F);
            } else {
                drawSphere(0F,0.015F,0F,0.15F,0.16F,0.13F,0xF6C934,1F);
                drawSphere(0F,-0.11F,-0.015F,0.105F,0.11F,0.10F,0xFFE36A,1F);
                drawSphere(-0.043F,-0.12F,-0.105F,0.018F,0.021F,0.012F,0x18131A,1F);
                drawSphere(0.043F,-0.12F,-0.105F,0.018F,0.021F,0.012F,0x18131A,1F);
                drawCone(0F,-0.07F,-0.105F,0.035F,0.055F,0xFF8B25,7);
                drawBox(-0.09F,0.14F,-0.035F,-0.02F,0.20F,0.035F,0xFFF0A1);
                drawBox(0.02F,0.14F,-0.035F,0.09F,0.20F,0.035F,0xFFF0A1);
            }
        }

        private void renderChinaHat(float time) {
            int gold = configuredColor(CHINA);
            drawRing(-0.505F, 0F, 0F, 0.30F, 0.035F, shade(gold,0.75F), 24);
            drawCone(0F,-0.50F,0F,0.30F,0.34F,gold,24);
            drawCone(0F,-0.78F,0F,0.012F,0.055F,shade(gold,1.35F),12);
        }

        private void renderHalo(float time) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, -0.64F + (float)Math.sin(time * 0.075F) * 0.014F, 0F);
            GlStateManager.rotate((float)(time * 1.35F), 0F, 1F, 0F);
            GlStateManager.rotate(9F, 1F, 0F, 0F);
            int purple = configuredColor(HALO);
            drawRing(0F,0F,0F,0.315F,0.026F,purple,64);
            drawRing(0F,0F,0F,0.265F,0.009F,shade(purple,1.55F),64);
            GlStateManager.pushMatrix();
            GlStateManager.rotate((float)(-time * 2.0F), 0F, 0F, 1F);
            drawRing(0F,0F,0F,0.355F,0.006F,0xE9D6FF,64);
            for (int i = 0; i < 3; i++) {
                float a = (float)(Math.PI * 2D * i / 3D);
                drawStar((float)Math.cos(a)*0.355F,0F,(float)Math.sin(a)*0.355F,
                    0.025F,0xFFFFFF,0.95F);
            }
            GlStateManager.popMatrix();
            GlStateManager.popMatrix();
        }

        private void renderCrown(float time) {
            int gold = configuredColor(CROWN);
            drawBox(-0.29F,-0.535F,-0.23F,0.29F,-0.475F,0.23F,shade(gold,0.85F));
            drawBox(-0.25F,-0.59F,-0.205F,0.25F,-0.535F,0.205F,gold);
            drawBox(-0.25F,-0.58F,-0.218F,0.25F,-0.555F,-0.205F,shade(gold,1.35F));
            for (int i = 0; i < 5; i++) {
                float x = -0.22F + i * 0.11F;
                float height = (i == 2 ? 0.21F : (i % 2 == 0 ? 0.16F : 0.13F));
                drawPyramid(x,-0.58F,-0.02F,0.065F,height,shade(gold,1.15F));
                drawSphere(x,-0.585F,-0.232F,0.018F,0.022F,0.012F,0xBFA0FF,0.98F);
            }
            float sparkle = 0.75F + 0.25F * (float)Math.sin(time * 0.18F);
            drawSphere(0F,-0.62F,-0.245F,0.047F,0.047F,0.02F,0xE84B91,sparkle);
            drawStar(0F,-0.79F,-0.015F,0.035F,0xF4E8FF,sparkle);
        }

        private void renderDemonHorns(float time) {
            int horn = configuredColor(HORNS);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * 0.20F,-0.43F,0F);
                GlStateManager.rotate(side * -23F,0F,0F,1F);
                drawConeBetween(0F,0F,0F,side*0.11F,-0.34F,0.02F,0.085F,horn,12);
                GlStateManager.popMatrix();
            }
        }

        private void renderBunnyEars(float time) {
            int white = configuredColor(BUNNY);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side*0.145F,-0.43F,0F);
                GlStateManager.rotate(side*(5F+(float)Math.sin(time*0.08F)*3F),0F,0F,1F);
                drawBox(-0.055F,-0.43F,-0.045F,0.055F,0.02F,0.045F,white);
                drawBox(-0.027F,-0.385F,-0.049F,0.027F,-0.035F,-0.045F,0xF09BC4);
                GlStateManager.popMatrix();
            }
        }

        private void renderOrbitingStars(float time) {
            int star = configuredColor(STARS);
            GlStateManager.pushMatrix();
            GlStateManager.rotate((float)(time * 1.05F), 0F, 1F, 0F);
            // Horizontal orbital belt around the lower torso.
            drawRing(0F, 0F, 0F, 0.34F, 0.008F, shade(star, 1.35F), 48);
            for (int i = 0; i < 4; i++) {
                float angle = (float)(Math.PI * 2D * i / 4D);
                float x = (float)Math.cos(angle) * 0.34F;
                float z = (float)Math.sin(angle) * 0.20F;
                float y = (float)Math.sin(time * 0.06F + i * 1.7F) * 0.065F;
                float pulse = 0.78F + 0.22F * (float)Math.sin(time * 0.16F + i);
                drawStar(x, y, z, 0.035F, i % 2 == 0 ? star : shade(star, 1.5F), pulse);
            }
            GlStateManager.popMatrix();
        }

        private void drawStar(float x, float y, float z, float radius, int rgb, float alpha) {
            glColor(rgb,alpha);
            GL11.glBegin(GL11.GL_TRIANGLES);
            vertex(x,y-radius,z); vertex(x+radius*0.22F,y-radius*0.22F,z);
            vertex(x+radius,y,z);
            vertex(x+radius,y,z); vertex(x+radius*0.22F,y+radius*0.22F,z);
            vertex(x,y+radius,z);
            vertex(x,y+radius,z); vertex(x-radius*0.22F,y+radius*0.22F,z);
            vertex(x-radius,y,z);
            vertex(x-radius,y,z); vertex(x-radius*0.22F,y-radius*0.22F,z);
            vertex(x,y-radius,z);
            GL11.glEnd();
        }

        private void drawRing(float centerY, float centerX, float centerZ, float radius,
                float thickness, int rgb, int slices) {
            glColor(rgb,1F);
            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= slices; i++) {
                double a = Math.PI * 2D * i / slices;
                float c = (float)Math.cos(a), sn = (float)Math.sin(a);
                vertex(centerX+c*(radius+thickness),centerY,centerZ+sn*(radius+thickness));
                vertex(centerX+c*(radius-thickness),centerY,centerZ+sn*(radius-thickness));
            }
            GL11.glEnd();
        }

        private void drawCone(float x, float baseY, float z, float radius,
                float height, int rgb, int slices) {
            drawConeBetween(x,baseY,z,x,baseY-height,z,radius,rgb,slices);
        }

        private void drawConeBetween(float x1,float y1,float z1,float x2,float y2,float z2,
                float radius,int rgb,int slices) {
            glColor(rgb,1F);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            vertex(x2,y2,z2);
            for (int i=0;i<=slices;i++) {
                double a=Math.PI*2D*i/slices;
                vertex(x1+(float)Math.cos(a)*radius,y1,z1+(float)Math.sin(a)*radius);
            }
            GL11.glEnd();
            glColor(shade(rgb,0.65F),1F);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            vertex(x1,y1,z1);
            for (int i=0;i<=slices;i++) {
                double a=Math.PI*2D*i/slices;
                vertex(x1+(float)Math.cos(a)*radius,y1,z1+(float)Math.sin(a)*radius);
            }
            GL11.glEnd();
        }

        private void drawPyramid(float x,float baseY,float z,float radius,float height,int rgb) {
            glColor(rgb,1F);
            GL11.glBegin(GL11.GL_TRIANGLES);
            for (int i=0;i<4;i++) {
                double a=Math.PI*2D*i/4D, b=Math.PI*2D*(i+1)/4D;
                vertex(x+(float)Math.cos(a)*radius,baseY,z+(float)Math.sin(a)*radius);
                vertex(x+(float)Math.cos(b)*radius,baseY,z+(float)Math.sin(b)*radius);
                vertex(x,baseY-height,z);
            }
            GL11.glEnd();
        }

        private void drawSphere(float x,float y,float z,float rx,float ry,float rz,int rgb,float alpha) {
            glColor(rgb,alpha);
            int stacks=8, slices=12;
            for (int i=0;i<stacks;i++) {
                double lat0=-Math.PI/2D+Math.PI*i/stacks;
                double lat1=-Math.PI/2D+Math.PI*(i+1)/stacks;
                GL11.glBegin(GL11.GL_QUAD_STRIP);
                for (int j=0;j<=slices;j++) {
                    double lon=Math.PI*2D*j/slices;
                    vertex(x+rx*Math.cos(lat0)*Math.cos(lon),y+ry*Math.sin(lat0),z+rz*Math.cos(lat0)*Math.sin(lon));
                    vertex(x+rx*Math.cos(lat1)*Math.cos(lon),y+ry*Math.sin(lat1),z+rz*Math.cos(lat1)*Math.sin(lon));
                }
                GL11.glEnd();
            }
        }
    }

    private class AveorMainMenu extends GuiScreen {
        @Override public void initGui() {
            buttonList.clear();
            int center = width / 2;
            int y = height / 2 - 12;
            buttonList.add(new GuiButton(0, center - 100, y, 200, 20, "Singleplayer"));
            buttonList.add(new GuiButton(1, center - 100, y + 25, 200, 20, "Multiplayer"));
            buttonList.add(new GuiButton(2, center - 100, y + 50, 98, 20, "Options"));
            buttonList.add(new GuiButton(3, center + 2, y + 50, 98, 20, "Quit"));
        }

        @Override protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id == 0) MC.displayGuiScreen(new GuiSelectWorld(this));
            if (button.id == 1) MC.displayGuiScreen(new GuiMultiplayer(this));
            if (button.id == 2) MC.displayGuiScreen(new GuiOptions(this, MC.gameSettings));
            if (button.id == 3) MC.shutdown();
        }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawGradientRect(0, 0, width, height, 0xFF100B24, 0xFF24113B);
            for (int i = 0; i < 90; i++) {
                int sx = (i * 127 + 31) % Math.max(1, width);
                int sy = (i * 71 + 17) % Math.max(1, height / 2 + 30);
                drawRect(sx, sy, sx + (i % 7 == 0 ? 2 : 1), sy + (i % 7 == 0 ? 2 : 1), 0xFFDDD2FF);
            }
            drawRect(0, height - 90, width, height, 0xFF100D20);
            drawCenteredString(fontRendererObj, "§lAVEOR CLIENT", width / 2, height / 2 - 92, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, "1.8.9  •  ASTRAL EDITION", width / 2, height / 2 - 76, 0xFFD7C7F5);
            super.drawScreen(mx, my, partial);
        }

        @Override public boolean doesGuiPauseGame() { return true; }
    }

    private static void openAveorFolder(File folder) {
        try {
            if (!folder.exists()) folder.mkdirs();
            if (java.awt.Desktop.isDesktopSupported()) java.awt.Desktop.getDesktop().open(folder);
        } catch (Exception ex) {
            System.err.println("[Aveor] Could not open folder: " + folder);
            ex.printStackTrace();
        }
    }

    private class Menu extends GuiScreen {
        private static final int ACCENT = 0xFF2B7FFF;
        private static final int PAGE = 0xF011141B;
        private static final int CARD = 0xFF181A20;
        private static final int BORDER = 0xFF2A2E38;
        private static final int MUTED = 0xFF9299A7;
        private final ResourceLocation MODULE_ICONS =
            new ResourceLocation(MODID, "textures/gui/module_icons.png");

        private int activeTab;
        private int scroll;
        private GuiTextField searchField;
        private float previewYaw;
        private boolean draggingPreview;
        private int lastPreviewMouseX;
        private int selectedEmote = 0;
        private final String[] EMOTE_NAMES = {"Wave", "Dance", "Cheer", "Laugh", "Cry", "Flex", "Point", "Shrug"};
        private final String[] EMOTE_ACTIONS = {"wave", "dance", "cheer", "laugh", "cry", "flex", "point", "shrug"};
        private final String[] EMOTE_GLYPHS = {"( waving )", "<(^_^)>", "\\o/", "xD", ";_;", "FLEX!", "--->", "shrug"};

        Menu(boolean cosmetics) { this.activeTab = cosmetics ? 1 : 0; }
        Menu(int tab) { this.activeTab = tab; }

        @Override public void initGui() {
            buttonList.clear();
            searchField = new GuiTextField(50, fontRendererObj, width - 218, 13, 198, 20);
            searchField.setMaxStringLength(40);
            searchField.setFocused(false);
        }

        private boolean cosmeticsTab() { return activeTab == 1; }
        private boolean emotesTab() { return activeTab == 3; }
        private int[] ids() { return cosmeticsTab() ? COSMETIC_IDS : MOD_IDS; }
        private int bodyX() { return 76; }
        private int bodyY() { return 78; }
        private int bodyW() { return width - 92; }
        private int previewW() { return 218; }
        private int previewX() { return bodyX() + bodyW() - previewW(); }
        private int gridW() { return cosmeticsTab() ? Math.max(190, bodyW() - previewW() - 14) : bodyW(); }
        private int columns() {
            int w = gridW();
            if (cosmeticsTab()) return w >= 400 ? 2 : 1;
            return w >= 640 ? 3 : (w >= 390 ? 2 : 1);
        }
        private int cardGap() { return 8; }
        private int cardWidth() { return (gridW() - (columns() - 1) * cardGap()) / columns(); }
        private int cardHeight() { return 58; }
        private int cardX(int index) { return bodyX() + (index % columns()) * (cardWidth() + cardGap()); }
        private int cardY(int index) { return bodyY() + ((index / columns()) - scroll) * (cardHeight() + cardGap()); }

        private int[] visibleIds() {
            String query = searchField == null ? "" : searchField.getText().toLowerCase(Locale.ROOT).trim();
            int[] all = ids();
            List<Integer> found = new ArrayList<Integer>();
            for (int id : all) {
                String name = NAMES[id].toLowerCase(Locale.ROOT);
                String desc = description(id).toLowerCase(Locale.ROOT);
                if (query.isEmpty() || name.contains(query) || desc.contains(query)) found.add(id);
            }
            int[] result = new int[found.size()];
            for (int i = 0; i < found.size(); i++) result[i] = found.get(i);
            return result;
        }

        private String description(int id) {
            switch (id) {
                case FPS: return "Reduce particle load";
                case CPS: return "Live mouse clicks per second";
                case XYZ: return "Player coordinates";
                case NAME: return "Display your username";
                case ARMOR: return "Equipment status overlay";
                case SPRINT: return "Toggle sprint while moving";
                case SNEAK: return "Toggle sneak";
                case CROSS: return "Custom crosshair";
                case BLOCK: return "Block selection outline";
                case HIT: return "Combat hit marker";
                case TNT: return "Primed TNT timer";
                case RAIN: return "Client weather effect";
                case SNOW: return "Ambient snow particles";
                case BRIGHT: return "Increased gamma";
                case ZOOM: return "Hold to zoom";
                case PHYSICS: return "Item display physics";
                case CHEST: return "Diamond chestplate cosmetic";
                case CAPE1: return "Flame cape with blaze icon";
                case CAPE2: return "Night sky cape with moon & stars";
                case WINGS: return "Animated Astral wings";
                case CUBE: return "Floating cube companion";
                case CHICK: return "Floating chick companion";
                case CHINA: return "Traditional cone hat";
                case HALO: return "Floating luminous halo";
                case CROWN: return "Jeweled royal crown";
                case HORNS: return "Curved demon horns";
                case BUNNY: return "Bunny ears";
                case PURPLE_CAPE: return "Aveor signature cape";
                case STARS: return "Orbiting star particles";
                case KEYS: return "WASD and jump display";
                case PING: return "Network latency";
                case DIRECTION: return "Current facing direction";
                case SPEED: return "Movement speed";
                case BIOME: return "Current biome name";
                case CLOCK: return "Local clock overlay";
                case POTIONS: return "Potion icons and timers";
                case REACH: return "Block reach display";
                case COORD_CARD: return "Compact coordinates card";
                case ARMOR_DURABILITY: return "Armor remaining durability";
                case FIREBALL: return "Nearby fireball tracker";
                case COMBO: return "Consecutive hit counter";
                default: return "Aveor client module";
            }
        }

        private void circle(float cx, float cy, float radius, int color) {
            float a = ((color >>> 24) & 255) / 255F;
            float r = ((color >>> 16) & 255) / 255F;
            float g = ((color >>> 8) & 255) / 255F;
            float b = (color & 255) / 255F;
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glColor4f(r, g, b, a);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            for (int i = 0; i <= 20; i++) {
                double angle = Math.PI * 2D * i / 20D;
                GL11.glVertex2f(cx + (float)Math.cos(angle) * radius,
                    cy + (float)Math.sin(angle) * radius);
            }
            GL11.glEnd();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.disableBlend();
            GlStateManager.enableTexture2D();
        }

        private void roundedRect(int x, int y, int w, int h, int radius, int color) {
            int r = Math.max(1, Math.min(radius, Math.min(w, h) / 2));
            Gui.drawRect(x + r, y, x + w - r, y + h, color);
            Gui.drawRect(x, y + r, x + w, y + h - r, color);
            circle(x + r, y + r, r, color);
            circle(x + w - r, y + r, r, color);
            circle(x + r, y + h - r, r, color);
            circle(x + w - r, y + h - r, r, color);
        }

        private void card(int x, int y, int w, int h, boolean hover) {
            roundedRect(x, y, w, h, 7, BORDER);
            roundedRect(x + 1, y + 1, w - 2, h - 2, 6,
                hover ? 0xFF202631 : CARD);
        }

        private void drawIcon(int id, int x, int y) {
            MC.getTextureManager().bindTexture(MODULE_ICONS);
            GlStateManager.enableTexture2D();
            GlStateManager.color(1F, 1F, 1F, 1F);
            int u = (id % 8) * 32;
            int v = (id / 8) * 32;
            Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, 32, 32, 256F, 192F);
            GlStateManager.color(1F, 1F, 1F, 1F);
        }

        private void drawToggle(int x, int y, boolean active) {
            roundedRect(x, y, 34, 17, 9, active ? ACCENT : 0xFF3A3F4B);
            circle(x + (active ? 25 : 9), y + 8.5F, 5.5F, 0xFFF5F7FA);
        }

        private void drawGear(int cx, int cy) {
            circle(cx, cy, 7F, 0xFF778191);
            circle(cx, cy, 2.5F, 0xFF181A20);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glLineWidth(2F);
            GL11.glColor4f(0.47F, 0.51F, 0.58F, 1F);
            GL11.glBegin(GL11.GL_LINES);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4D;
                GL11.glVertex2d(cx + Math.cos(a) * 7, cy + Math.sin(a) * 7);
                GL11.glVertex2d(cx + Math.cos(a) * 9, cy + Math.sin(a) * 9);
            }
            GL11.glEnd();
            GL11.glLineWidth(1F);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
        }

        private void drawSidebar() {
            roundedRect(8, 8, 54, height - 16, 10, 0xFF181A20);
            roundedRect(17, 17, 36, 36, 10, ACCENT);
            fontRendererObj.drawString("A", 30, 28, 0xFFFFFFFF, true);
            String[] labels = {"M", "C", "H", "S"};
            for (int i = 0; i < labels.length; i++) {
                int y = 76 + i * 48;
                boolean active = (i == 0 && activeTab == 0) || (i == 1 && activeTab == 1);
                if (active) roundedRect(14, y - 7, 42, 38, 8, 0xFF293D5D);
                drawCenteredString(fontRendererObj, labels[i], 35, y + 4,
                    active ? 0xFF75AFFF : MUTED);
            }
            fontRendererObj.drawString("AVEOR", 19, height - 31, 0xFFBEC6D3, true);
        }

        private void drawNavTab(int x, int y, int w, String label, boolean active) {
            if (active) roundedRect(x, y, w, 24, 6, 0xFF253B5A);
            fontRendererObj.drawString(label, x + 10, y + 8,
                active ? 0xFF8DBDFF : 0xFFB3BAC6, active);
        }

        private void drawCard(int id, int index, int mx, int my) {
            int x = cardX(index), y = cardY(index), w = cardWidth(), h = cardHeight();
            boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
            card(x, y, w, h, hover);
            drawIcon(id, x + 8, y + 13);
            int textX = x + 47;
            int reserved = 92;
            fontRendererObj.drawString(NAMES[id], textX, y + 14,
                0xFFF2F5FA, true);
            fontRendererObj.drawString(description(id), textX, y + 31,
                MUTED, false);
            int toggleX = x + w - 65;
            drawToggle(toggleX, y + 20, on[id]);
            drawGear(x + w - 16, y + 28);
        }

        private void drawEmotesPage(int mx, int my) {
            fontRendererObj.drawString("EMOTES", bodyX(), 72, 0xFFF1F5FB, true);
            fontRendererObj.drawString("Choose an emote — plays on you only (no chat)", bodyX() + 58, 72, MUTED, false);
            int x = bodyX(), y = bodyY();
            for (int i = 0; i < EMOTE_NAMES.length; i++) {
                int cx = x + (i % 2) * 190, cy = y + 12 + (i / 2) * 62;
                boolean hover = mx >= cx && mx <= cx + 178 && my >= cy && my <= cy + 52;
                roundedRect(cx, cy, 178, 52, 7, i == selectedEmote ? 0xFF315B91 : (hover ? 0xFF303744 : CARD));
                fontRendererObj.drawString(EMOTE_NAMES[i], cx + 12, cy + 10, 0xFFF2F5FA, true);
                fontRendererObj.drawString(EMOTE_GLYPHS[i], cx + 12, cy + 29, 0xFFB9C7D9, false);
            }
            int px = x + bodyW() - 210;
            card(px, y + 12, 198, 276, false);
            fontRendererObj.drawString("EMOTE PREVIEW", px + 13, y + 25, 0xFF8DBDFF, true);
            drawCenteredString(fontRendererObj, EMOTE_NAMES[selectedEmote], px + 99, y + 88, 0xFFF2F5FA);
            drawCenteredString(fontRendererObj, EMOTE_GLYPHS[selectedEmote], px + 99, y + 122, 0xFFFFFFFF);
            fontRendererObj.drawString("Type:", px + 13, y + 174, MUTED, false);
            fontRendererObj.drawString("Client emote — visible to you", px + 13, y + 191, 0xFFDCE4EF, false);
            roundedRect(px + 14, y + 252, 170, 34, 7, ACCENT);
            drawCenteredString(fontRendererObj, "USE EMOTE", px + 99, y + 264, 0xFFFFFFFF);
        }

        private void drawCosmeticPreview(int mx, int my) {
            int x = previewX(), y = bodyY(), w = previewW(), h = height - bodyY() - 34;
            card(x, y, w, h, mx >= x && mx <= x + w && my >= y && my <= y + h);
            fontRendererObj.drawString("LIVE PREVIEW", x + 13, y + 12, 0xFFF1F5FB, true);
            fontRendererObj.drawString("Drag to rotate", x + 13, y + 27, MUTED, false);
            roundedRect(x + 10, y + 47, w - 20, Math.max(120, h - 124), 8, 0xFF202633);

            if (MC.thePlayer != null) {
                int baseX = x + w / 2;
                int baseY = y + h - 76;
                float virtualMouseX = baseX + previewYaw;
                float virtualMouseY = baseY - 50F;
                GlStateManager.color(1F, 1F, 1F, 1F);
                GuiInventory.drawEntityOnScreen(baseX, baseY, 48,
                    virtualMouseX, virtualMouseY, MC.thePlayer);
            } else {
                drawCenteredString(fontRendererObj, "Join a world to preview", x + w / 2,
                    y + h / 2, 0xFFB9C2D0);
            }

            int listY = y + h - 57;
            fontRendererObj.drawString("EQUIPPED", x + 13, listY, 0xFF8DBDFF, true);
            String[] equipped = new String[6];
            int count = 0;
            int[] cosmetics = COSMETIC_IDS;
            for (int id : cosmetics) {
                if (on[id] && count < equipped.length) equipped[count++] = NAMES[id];
            }
            if (count == 0) {
                fontRendererObj.drawString("No cosmetics equipped", x + 13, listY + 14, MUTED, false);
            } else {
                String line = "";
                for (int i = 0; i < count; i++) {
                    String next = (line.isEmpty() ? "" : "  •  ") + equipped[i];
                    if (fontRendererObj.getStringWidth(line + next) > w - 24) {
                        fontRendererObj.drawString(line, x + 13, listY + 14, 0xFFDFE5EE, false);
                        line = equipped[i];
                        listY += 10;
                    } else line += next;
                }
                if (!line.isEmpty()) fontRendererObj.drawString(line, x + 13, listY + 14, 0xFFDFE5EE, false);
            }
        }

        private void drawPageBackground() {
            drawGradientRect(0, 0, width, height, 0xFF10141B, 0xFF111722);
            roundedRect(8, 8, width - 16, height - 16, 10, PAGE);
            drawSidebar();
            fontRendererObj.drawString("AVEOR CLIENT", bodyX(), 15, 0xFFF4F7FC, true);
            fontRendererObj.drawString("Minecraft 1.8.9  •  Personal client", bodyX(), 29, MUTED, false);
            drawNavTab(bodyX(), 43, 67, "Mods", activeTab == 0);
            drawNavTab(bodyX() + 73, 43, 92, "Cosmetics", activeTab == 1);
            drawNavTab(bodyX() + 171, 43, 95, "HUD Editor", false);
            drawNavTab(bodyX() + 272, 43, 78, "Settings", activeTab == 2);
            drawNavTab(bodyX() + 356, 43, 76, "Emotes", activeTab == 3);

            roundedRect(width - 218, 12, 198, 21, 7, BORDER);
            roundedRect(width - 217, 13, 196, 19, 6, 0xFF181A20);
            searchField.drawTextBox();
            if (searchField.getText().isEmpty() && !searchField.isFocused()) {
                fontRendererObj.drawString("Search modules...", searchField.xPosition + 6,
                    searchField.yPosition + 6, 0xFF7D8796, false);
            }
        }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawPageBackground();
            if (emotesTab()) {
                drawEmotesPage(mx, my);
            } else if (activeTab == 2) {
                card(bodyX(), bodyY(), bodyW(), 224, false);
                fontRendererObj.drawString("CLIENT SETTINGS", bodyX() + 16, bodyY() + 15, 0xFFF1F5FB, true);
                fontRendererObj.drawString("Toggle Sprint: " + Keyboard.getKeyName(sprintKeyCode),
                    bodyX() + 16, bodyY() + 42, 0xFFCAD2DE, false);
                fontRendererObj.drawString("Zoom: " + Keyboard.getKeyName(zoomKeyCode) + "   Open Emotes: " + Keyboard.getKeyName(Keyboard.KEY_B),
                    bodyX() + 16, bodyY() + 60, 0xFFCAD2DE, false);
                fontRendererObj.drawString("FPS Boost", bodyX() + 16, bodyY() + 82, 0xFFCAD2DE, false);
                drawToggle(bodyX() + 174, bodyY() + 78, fpsBoost);
                fontRendererObj.drawString("Hide Boss Bar", bodyX() + 16, bodyY() + 108, 0xFFCAD2DE, false);
                drawToggle(bodyX() + 174, bodyY() + 104, hideBossBar);
                fontRendererObj.drawString("Low Fire", bodyX() + 16, bodyY() + 134, 0xFFCAD2DE, false);
                drawToggle(bodyX() + 174, bodyY() + 130, lowFire);
                roundedRect(bodyX() + 16, bodyY() + 164, 130, 25, 6, ACCENT);
                fontRendererObj.drawString("Screenshot Viewer", bodyX() + 29, bodyY() + 173, 0xFFFFFFFF, true);
                roundedRect(bodyX() + 154, bodyY() + 164, 100, 25, 6, 0xFF39445A);
                fontRendererObj.drawString("Clips", bodyX() + 188, bodyY() + 173, 0xFFFFFFFF, true);
                fontRendererObj.drawString("Settings are saved in config/aveorclient.properties",
                    bodyX() + 16, bodyY() + 202, MUTED, false);
            } else {
                fontRendererObj.drawString(activeTab == 0 ? "MODULES" : "COSMETICS",
                    bodyX(), 72, 0xFFF1F5FB, true);
                fontRendererObj.drawString(activeTab == 0 ? "Customize your client" : "Equip and preview your look",
                    bodyX() + 70, 72, MUTED, false);
                if (cosmeticsTab()) {
                    roundedRect(previewX() + 4, 44, previewW() - 8, 22, 7, ACCENT);
                    fontRendererObj.drawString("ASTRAL SET", previewX() + 19, 51, 0xFFFFFFFF, true);
                }

                int[] current = visibleIds();
                int maxVisibleY = height - 24;
                for (int i = 0; i < current.length; i++) {
                    int y = cardY(i);
                    if (y + cardHeight() < bodyY() || y > maxVisibleY) continue;
                    drawCard(current[i], i, mx, my);
                }
                if (current.length == 0) {
                    fontRendererObj.drawString("No matching entries", bodyX() + 12, bodyY() + 20, MUTED, false);
                }
                if (cosmeticsTab()) drawCosmeticPreview(mx, my);
            }
            super.drawScreen(mx, my, partial);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            searchField.mouseClicked(mx, my, button);
            if (button == 0 && my >= 43 && my <= 67) {
                if (mx >= bodyX() && mx < bodyX() + 70) { activeTab = 0; scroll = 0; }
                else if (mx >= bodyX() + 73 && mx < bodyX() + 167) { activeTab = 1; scroll = 0; }
                else if (mx >= bodyX() + 171 && mx < bodyX() + 270) { MC.displayGuiScreen(new HudEditor()); }
                else if (mx >= bodyX() + 272 && mx < bodyX() + 352) { activeTab = 2; }
                else if (mx >= bodyX() + 356 && mx < bodyX() + 434) { activeTab = 3; scroll = 0; }
                searchField.setText("");
                return;
            }
            if (button == 0 && emotesTab()) {
                int ex = bodyX(), ey = bodyY();
                for (int i = 0; i < EMOTE_NAMES.length; i++) {
                    int cx = ex + (i % 2) * 190, cy = ey + 12 + (i / 2) * 62;
                    if (mx >= cx && mx <= cx + 178 && my >= cy && my <= cy + 52) { selectedEmote = i; return; }
                }
                if (mx >= ex + bodyW() - 190 && mx <= ex + bodyW() - 20 && my >= ey + 252 && my <= ey + 286) {
                    AveorClient.playEmote(selectedEmote);
                    MC.displayGuiScreen(null);
                    return;
                }
            }
            if (button == 0 && activeTab == 2) {
                int sx = bodyX(), sy = bodyY();
                if (mx >= sx + 150 && mx <= sx + 220 && my >= sy + 74 && my <= sy + 98) {
                    fpsBoost = !fpsBoost;
                    save();
                    return;
                }
                if (mx >= sx + 150 && mx <= sx + 220 && my >= sy + 100 && my <= sy + 124) {
                    hideBossBar = !hideBossBar;
                    save();
                    return;
                }
                if (mx >= sx + 150 && mx <= sx + 220 && my >= sy + 126 && my <= sy + 150) {
                    lowFire = !lowFire;
                    save();
                    return;
                }
                if (my >= sy + 160 && my <= sy + 193 && mx >= sx + 12 && mx <= sx + 150) {
                    MC.displayGuiScreen(new ScreenshotViewer());
                    return;
                }
                if (my >= sy + 160 && my <= sy + 193 && mx >= sx + 150 && mx <= sx + 270) {
                    openAveorFolder(new File(MC.mcDataDir, "clips"));
                    return;
                }
            }
            if (button == 0 && cosmeticsTab() && my >= 44 && my <= 66
                    && mx >= previewX() + 4 && mx <= previewX() + previewW() - 4) {
                applyAstralPreset();
                return;
            }
            if (button == 0 && cosmeticsTab()) {
                int px = previewX(), py = bodyY(), pw = previewW(), ph = height - bodyY() - 34;
                if (mx >= px && mx <= px + pw && my >= py && my <= py + ph) {
                    draggingPreview = true;
                    lastPreviewMouseX = mx;
                    return;
                }
            }
            if (button == 0 && activeTab != 2) {
                int[] current = visibleIds();
                for (int i = 0; i < current.length; i++) {
                    int id = current[i], x = cardX(i), y = cardY(i), w = cardWidth(), h = cardHeight();
                    if (y < bodyY() || y + h > height - 20 || mx < x || mx >= x + w || my < y || my >= y + h) continue;
                    if (mx >= x + w - 31) {
                        MC.displayGuiScreen(new Options(id, cosmeticsTab()));
                    } else if (mx >= x + w - 72) {
                        on[id] = !on[id];
                        if (on[id] && (id == CAPE1 || id == CAPE2 || id == PURPLE_CAPE)) {
                            if (id != CAPE1) on[CAPE1] = false;
                            if (id != CAPE2) on[CAPE2] = false;
                            if (id != PURPLE_CAPE) on[PURPLE_CAPE] = false;
                        }
                        save();
                    } else {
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

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (searchField.textboxKeyTyped(typedChar, keyCode)) { scroll = 0; return; }
            if (keyCode == Keyboard.KEY_ESCAPE) { MC.displayGuiScreen(null); return; }
            super.keyTyped(typedChar, keyCode);
        }

        @Override protected void mouseClickMove(int mx, int my, int button, long elapsed) {
            if (draggingPreview && button == 0) {
                previewYaw += (mx - lastPreviewMouseX) * 1.15F;
                previewYaw = Math.max(-105F, Math.min(105F, previewYaw));
                lastPreviewMouseX = mx;
            }
        }

        @Override protected void mouseReleased(int mx, int my, int state) {
            if (state == 0) draggingPreview = false;
        }

        @Override public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0 && activeTab != 2) {
                int rows = (visibleIds().length + columns() - 1) / columns();
                int visibleRows = Math.max(1, (height - bodyY() - 28) / (cardHeight() + cardGap()));
                int maxScroll = Math.max(0, rows - visibleRows);
                scroll = Math.max(0, Math.min(maxScroll, scroll + (wheel < 0 ? 1 : -1)));
            }
        }

        @Override public void updateScreen() {
            if (searchField != null) searchField.updateCursorCounter();
        }
        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    /**
     * Radial emote wheel opened with the B key.
     * Move the mouse to highlight a sector, left-click to play the emote and close.
     * Escape or right-click cancels.
     */
    private static class EmoteWheel extends GuiScreen {
        private final String[] NAMES = {"Wave", "Dance", "Cheer", "Laugh", "Cry", "Flex", "Point", "Shrug"};
        private final String[] ACTIONS = {
            "wave", "dance", "cheer", "laugh",
            "cry", "flex", "point", "shrug"
        };
        private final String[] GLYPHS = {
            "( waving )", "<(^_^)>", "\\o/", "xD",
            ";_;", "FLEX!", "--->", "shrug"
        };
        private final int COUNT = 8;
        private final float OUTER = 110F;
        private final float INNER = 42F;
        private int hovered = -1;

        @Override public void drawScreen(int mx, int my, float partial) {
            // Dim background so the world is still visible behind the wheel
            drawGradientRect(0, 0, width, height, 0xAA0A0E16, 0xAA0A0E16);

            int cx = width / 2;
            int cy = height / 2;
            hovered = angleToIndex(mx, my, cx, cy);

            // Outer ring fill
            drawRing(cx, cy, INNER, OUTER, 0xE0181C28);

            // Sector highlights and dividers
            for (int i = 0; i < COUNT; i++) {
                float a0 = (float) (i * Math.PI * 2.0 / COUNT - Math.PI / 2.0 - Math.PI / COUNT);
                float a1 = a0 + (float) (Math.PI * 2.0 / COUNT);
                int color = (i == hovered) ? 0xE02B7FFF : 0x00000000;
                if (i == hovered) {
                    drawSector(cx, cy, INNER + 2, OUTER - 2, a0 + 0.02F, a1 - 0.02F, color);
                }
                // Divider lines
                float mid = a0;
                float dx = (float) Math.cos(mid);
                float dy = (float) Math.sin(mid);
                drawLine(cx + dx * INNER, cy + dy * INNER, cx + dx * OUTER, cy + dy * OUTER, 0x55FFFFFF);
            }

            // Inner circle
            drawFilledCircle(cx, cy, INNER - 2, 0xF011141B);
            drawCenteredString(fontRendererObj, "EMOTES", cx, cy - 6, 0xFFF1F5FB);
            drawCenteredString(fontRendererObj, "B to close", cx, cy + 6, 0xFF9299A7);

            // Labels around the ring
            for (int i = 0; i < COUNT; i++) {
                float mid = (float) (i * Math.PI * 2.0 / COUNT - Math.PI / 2.0);
                float r = (INNER + OUTER) * 0.5F;
                int lx = cx + (int) (Math.cos(mid) * r);
                int ly = cy + (int) (Math.sin(mid) * r);
                int col = (i == hovered) ? 0xFFFFFFFF : 0xFFDCE4EF;
                drawCenteredString(fontRendererObj, NAMES[i], lx, ly - 10, col);
                drawCenteredString(fontRendererObj, GLYPHS[i], lx, ly + 2, (i == hovered) ? 0xFFB8D4FF : 0xFF8A93A5);
            }

            // Tooltip for hovered emote
            if (hovered >= 0) {
                String tip = NAMES[hovered] + "  (client emote)";
                int tw = fontRendererObj.getStringWidth(tip);
                int tx = cx - tw / 2;
                int ty = cy + (int) OUTER + 18;
                drawRect(tx - 6, ty - 3, tx + tw + 6, ty + 12, 0xE0181C28);
                fontRendererObj.drawString(tip, tx, ty, 0xFFDCE4EF, false);
            }

            super.drawScreen(mx, my, partial);
        }

        private int angleToIndex(int mx, int my, int cx, int cy) {
            double dx = mx - cx;
            double dy = my - cy;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < INNER || dist > OUTER + 20) return -1;
            double ang = Math.atan2(dy, dx); // -PI .. PI, 0 = east
            // Rotate so 0 is top (north), then map to 0..COUNT
            ang = ang + Math.PI / 2.0;
            if (ang < 0) ang += Math.PI * 2.0;
            int idx = (int) (ang / (Math.PI * 2.0 / COUNT));
            if (idx < 0) idx = 0;
            if (idx >= COUNT) idx = COUNT - 1;
            return idx;
        }

        private void drawSector(int cx, int cy, float inner, float outer, float a0, float a1, int argb) {
            float a = ((argb >> 24) & 255) / 255F;
            float r = ((argb >> 16) & 255) / 255F;
            float g = ((argb >> 8) & 255) / 255F;
            float b = (argb & 255) / 255F;
            GlStateManager.enableBlend();
            GlStateManager.disableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glColor4f(r, g, b, a);
            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            int steps = 16;
            for (int i = 0; i <= steps; i++) {
                float t = a0 + (a1 - a0) * i / steps;
                float cos = (float) Math.cos(t);
                float sin = (float) Math.sin(t);
                GL11.glVertex2f(cx + cos * outer, cy + sin * outer);
                GL11.glVertex2f(cx + cos * inner, cy + sin * inner);
            }
            GL11.glEnd();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GL11.glColor4f(1F, 1F, 1F, 1F);
        }

        private void drawRing(int cx, int cy, float inner, float outer, int argb) {
            drawSector(cx, cy, inner, outer, 0F, (float) (Math.PI * 2.0), argb);
        }

        private void drawFilledCircle(int cx, int cy, float radius, int argb) {
            float a = ((argb >> 24) & 255) / 255F;
            float r = ((argb >> 16) & 255) / 255F;
            float g = ((argb >> 8) & 255) / 255F;
            float b = (argb & 255) / 255F;
            GlStateManager.enableBlend();
            GlStateManager.disableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glColor4f(r, g, b, a);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            int steps = 32;
            for (int i = 0; i <= steps; i++) {
                float t = (float) (Math.PI * 2.0 * i / steps);
                GL11.glVertex2f(cx + (float) Math.cos(t) * radius, cy + (float) Math.sin(t) * radius);
            }
            GL11.glEnd();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GL11.glColor4f(1F, 1F, 1F, 1F);
        }

        private void drawLine(float x1, float y1, float x2, float y2, int argb) {
            float a = ((argb >> 24) & 255) / 255F;
            float r = ((argb >> 16) & 255) / 255F;
            float g = ((argb >> 8) & 255) / 255F;
            float b = (argb & 255) / 255F;
            GlStateManager.enableBlend();
            GlStateManager.disableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glColor4f(r, g, b, a);
            GL11.glLineWidth(1.5F);
            GL11.glBegin(GL11.GL_LINES);
            GL11.glVertex2f(x1, y1);
            GL11.glVertex2f(x2, y2);
            GL11.glEnd();
            GL11.glLineWidth(1F);
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GL11.glColor4f(1F, 1F, 1F, 1F);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 0 && hovered >= 0) {
                AveorClient.playEmote(hovered);
                MC.displayGuiScreen(null);
                return;
            }
            if (button == 1) {
                MC.displayGuiScreen(null);
                return;
            }
            super.mouseClicked(mx, my, button);
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_B) {
                MC.displayGuiScreen(null);
                return;
            }
            super.keyTyped(typedChar, keyCode);
        }

        @Override public boolean doesGuiPauseGame() { return false; }
    }

    /** In-client screenshot browser with a preview and file renaming. */
    private class ScreenshotViewer extends GuiScreen {
        private final File folder = new File(MC.mcDataDir, "screenshots");
        private final List<File> screenshots = new ArrayList<File>();
        private int selected = -1;
        private int scroll;
        private GuiTextField renameField;
        private ResourceLocation previewTexture;
        private DynamicTexture dynamicTexture;
        private int previewImageWidth, previewImageHeight;
        private String status = "Select a screenshot to preview or rename it.";

        @Override public void initGui() {
            buttonList.clear();
            if (!folder.exists()) folder.mkdirs();
            refreshFiles();
            renameField = new GuiTextField(20, fontRendererObj, width - 172, height - 55, 150, 18);
            renameField.setMaxStringLength(100);
            if (selected >= 0 && selected < screenshots.size()) {
                String name = screenshots.get(selected).getName();
                renameField.setText(name.substring(0, name.lastIndexOf('.')));
            }
            buttonList.add(new GuiButton(1, width - 172, height - 31, 72, 20, "Rename"));
            buttonList.add(new GuiButton(2, width - 94, height - 31, 72, 20, "Open Folder"));
            buttonList.add(new GuiButton(3, 12, height - 31, 70, 20, "Refresh"));
        }

        private void refreshFiles() {
            screenshots.clear();
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    String n = file.getName().toLowerCase(Locale.ROOT);
                    if (file.isFile() && (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"))) screenshots.add(file);
                }
            }
            java.util.Collections.sort(screenshots, new java.util.Comparator<File>() {
                public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); }
            });
            if (selected >= screenshots.size()) selected = screenshots.size() - 1;
        }

        private void loadPreview() {
            if (selected < 0 || selected >= screenshots.size()) return;
            try {
                BufferedImage image = ImageIO.read(screenshots.get(selected));
                if (image == null) { status = "Could not read that image."; return; }
                previewImageWidth = image.getWidth();
                previewImageHeight = image.getHeight();
                dynamicTexture = new DynamicTexture(image);
                previewTexture = MC.getTextureManager().getDynamicTextureLocation("aveor_screenshot_preview", dynamicTexture);
                String name = screenshots.get(selected).getName();
                renameField.setText(name.substring(0, name.lastIndexOf('.')));
                status = image.getWidth() + " x " + image.getHeight() + "  •  " + name;
            } catch (IOException ex) { status = "Could not load screenshot."; }
        }

        @Override protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id == 2) { openAveorFolder(folder); return; }
            if (button.id == 3) { refreshFiles(); selected = -1; previewTexture = null; status = "Screenshot list refreshed."; return; }
            if (button.id == 1) {
                if (selected < 0 || selected >= screenshots.size()) { status = "Select a screenshot first."; return; }
                String base = renameField.getText().trim().replaceAll("[\\\\/:*?\"<>|]", "_");
                if (base.isEmpty() || base.equals(".") || base.equals("..")) { status = "Enter a valid filename."; return; }
                File oldFile = screenshots.get(selected);
                String oldName = oldFile.getName();
                String ext = oldName.substring(oldName.lastIndexOf('.'));
                File newFile = new File(folder, base + ext);
                if (newFile.exists() && !newFile.equals(oldFile)) { status = "A screenshot with that name already exists."; return; }
                if (oldFile.renameTo(newFile)) { refreshFiles(); selected = screenshots.indexOf(newFile); loadPreview(); status = "Screenshot renamed."; }
                else status = "Rename failed. Check file permissions.";
            }
        }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawGradientRect(0, 0, width, height, 0xFF10141B, 0xFF171D29);
            drawCenteredString(fontRendererObj, "SCREENSHOT VIEWER", width / 2, 12, 0xFFF1F5FB);
            drawRect(10, 34, width / 2 - 8, height - 62, 0xFF202632);
            drawRect(width / 2, 34, width - 10, height - 62, 0xFF202632);
            int visible = Math.max(1, (height - 104) / 22);
            for (int i = scroll; i < screenshots.size() && i < scroll + visible; i++) {
                int y = 40 + (i - scroll) * 22;
                if (i == selected) drawRect(14, y - 2, width / 2 - 12, y + 18, 0xFF315B91);
                String name = screenshots.get(i).getName();
                fontRendererObj.drawString(fontRendererObj.trimStringToWidth(name, width / 2 - 32), 20, y + 3, i == selected ? 0xFFFFFFFF : 0xFFD0D7E2, false);
            }
            if (screenshots.isEmpty()) fontRendererObj.drawString("No screenshots found", 24, 52, 0xFFADB7C6, false);
            if (previewTexture != null) {
                MC.getTextureManager().bindTexture(previewTexture);
                int maxW = width / 2 - 38, maxH = height - 130;
                try {
                    BufferedImage img = ImageIO.read(screenshots.get(selected));
                    float scale = Math.min((float)maxW / img.getWidth(), (float)maxH / img.getHeight());
                    int w = Math.max(1, (int)(img.getWidth() * scale)), h = Math.max(1, (int)(img.getHeight() * scale));
                    Gui.drawModalRectWithCustomSizedTexture(width * 3 / 4 - w / 2, 48 + (maxH - h) / 2, 0, 0, w, h, previewImageWidth, previewImageHeight);
                } catch (Exception ignored) { }
            } else drawCenteredString(fontRendererObj, "Choose an image from the list", width * 3 / 4, height / 2, 0xFFADB7C6);
            fontRendererObj.drawString(status, 12, height - 52, 0xFFADB7C6, false);
            renameField.drawTextBox();
            if (renameField.getText().isEmpty() && !renameField.isFocused()) fontRendererObj.drawString("New screenshot name", renameField.xPosition + 4, renameField.yPosition + 5, 0xFF7D8796, false);
            super.drawScreen(mx, my, partial);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            renameField.mouseClicked(mx, my, button);
            if (button == 0 && mx >= 14 && mx < width / 2 - 12 && my >= 38 && my < height - 62) {
                int index = scroll + (my - 40) / 22;
                if (index >= 0 && index < screenshots.size()) { selected = index; loadPreview(); }
            }
            super.mouseClicked(mx, my, button);
        }

        @Override protected void keyTyped(char c, int key) throws IOException {
            if (renameField.textboxKeyTyped(c, key)) return;
            if (key == Keyboard.KEY_ESCAPE) { MC.displayGuiScreen(new Menu(false)); return; }
            if (key == Keyboard.KEY_UP) scroll = Math.max(0, scroll - 1);
            if (key == Keyboard.KEY_DOWN) scroll = Math.min(Math.max(0, screenshots.size() - 1), scroll + 1);
            super.keyTyped(c, key);
        }

        @Override public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0) scroll = Math.max(0, Math.min(Math.max(0, screenshots.size() - 1), scroll + (wheel > 0 ? -1 : 1) * 3));
        }

        @Override public boolean doesGuiPauseGame() { return true; }
    }

    private class HudEditor extends GuiScreen {
        private int dragging = -1;
        private int grabX;
        private int grabY;
        private int selected = -1;
        private final int[] editable = {FPS, CPS, XYZ, SPRINT, SNEAK, NAME, ARMOR,
            KEYS, PING, DIRECTION, SPEED, BIOME, CLOCK, POTIONS, REACH,
            COORD_CARD, ARMOR_DURABILITY, FIREBALL, COMBO};

        private String preview(int id) {
            switch (id) {
                case FPS: return "FPS " + Minecraft.getDebugFPS();
                case CPS: return "CPS 0 / 0";
                case XYZ: return "X 100.0  Y 64.0  Z -20.0";
                case NAME: return MC.getSession().getUsername();
                case ARMOR: return "Armor Status";
                case KEYS: return "W A S D";
                case PING: return "Ping 42 ms";
                case DIRECTION: return "Facing North";
                case SPEED: return "Speed 0.00 m/s";
                case BIOME: return "Biome Plains";
                case CLOCK: return "12:00:00";
                case POTIONS: return "Potion Effects";
                case REACH: return "Reach 3.00";
                case COORD_CARD: return "XYZ 100 / 64 / -20";
                case ARMOR_DURABILITY: return "Armor Durability";
                case FIREBALL: return "Fireball: none";
                case COMBO: return "Combo 0";
                case SPRINT: return "Sprinting";
                default: return "Sneaking";
            }
        }

        private int widgetWidth(int id) {
            return Math.max(48, (int)(fontRendererObj.getStringWidth(preview(id)) * SIZES[size[id]]) + 12);
        }

        private int widgetHeight(int id) {
            return Math.max(20, line(id) + 7);
        }

        private int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawDefaultBackground();
            drawRect(0, 0, width, height, 0x99080610);
            drawCenteredString(fontRendererObj, "MOVE HUD WIDGETS", width / 2, 12, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, "Click to select • drag to any edge • ESC to save", width / 2, 26, 0xFFE2DDEC);

            for (int id : editable) {
                if (!on[id] && !(id == SPRINT && sprinting) && !(id == SNEAK && sneaking)) continue;
                int ww = widgetWidth(id);
                int hh = widgetHeight(id);
                int x = clamp(hudX[id], 0, Math.max(0, width - ww));
                int y = clamp(hudY[id], 0, Math.max(0, height - hh));
                hudX[id] = x;
                hudY[id] = y;
                drawRect(x, y, x + ww, y + hh, 0xD9221D30);
                drawRect(x, y, x + 2, y + hh, 0xFF9B5CF6);
                // Crisp editor preview: no fractional transform and no text shadow.
                fontRendererObj.drawString(preview(id), x + 6, y + 6, 0xFFFFFFFF, false);
                if (selected == id) {
                    drawRect(x, y, x + ww, y + 1, 0xFFE0C7FF);
                    drawRect(x, y + hh - 1, x + ww, y + hh, 0xFFE0C7FF);
                    drawRect(x, y, x + 1, y + hh, 0xFFE0C7FF);
                    drawRect(x + ww - 1, y, x + ww, y + hh, 0xFFE0C7FF);
                }
            }

            if (selected >= 0) {
                drawRect(width / 2 - 105, height - 34, width / 2 + 105, height - 8, 0xE9221D30);
                drawRect(width / 2 - 91, height - 30, width / 2 - 65, height - 12, 0xFF49365F);
                drawCenteredString(fontRendererObj, "-", width / 2 - 78, height - 26, 0xFFFFFFFF);
                drawCenteredString(fontRendererObj, "SIZE " + SIZES[size[selected]] + "x", width / 2, height - 26, 0xFFE8D9FF);
                drawRect(width / 2 + 65, height - 30, width / 2 + 91, height - 12, 0xFF49365F);
                drawCenteredString(fontRendererObj, "+", width / 2 + 78, height - 26, 0xFFFFFFFF);
            } else {
                drawCenteredString(fontRendererObj, "Select a visible widget to resize it", width / 2, height - 20, 0xFFD9C5FF);
            }
            super.drawScreen(mx, my, partial);
        }

        @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (button == 0 && selected >= 0 && my >= height - 34 && my <= height - 8) {
                if (mx >= width / 2 - 91 && mx <= width / 2 - 65) size[selected] = Math.max(0, size[selected] - 1);
                if (mx >= width / 2 + 65 && mx <= width / 2 + 91) size[selected] = Math.min(SIZES.length - 1, size[selected] + 1);
                save();
                return;
            }
            if (button == 0) {
                for (int id : editable) {
                    if (!on[id] && !(id == SPRINT && sprinting) && !(id == SNEAK && sneaking)) continue;
                    int x = hudX[id];
                    int y = hudY[id];
                    int ww = widgetWidth(id);
                    int hh = widgetHeight(id);
                    if (mx >= x && mx <= x + ww && my >= y && my <= y + hh) {
                        selected = id;
                        dragging = id;
                        grabX = mx - x;
                        grabY = my - y;
                        return;
                    }
                }
            }
            super.mouseClicked(mx, my, button);
        }

        @Override protected void mouseClickMove(int mx, int my, int button, long elapsed) {
            if (dragging >= 0 && button == 0) {
                int ww = widgetWidth(dragging);
                int hh = widgetHeight(dragging);
                hudX[dragging] = clamp(mx - grabX, 0, Math.max(0, width - ww));
                hudY[dragging] = clamp(my - grabY, 0, Math.max(0, height - hh));
            }
        }

        @Override protected void mouseReleased(int mx, int my, int state) {
            if (state == 0) {
                dragging = -1;
                save();
            }
        }

        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }

    private class Options extends GuiScreen {
        private final int id;
        private final boolean cosmetics;
        private boolean waitingForKey;

        Options(int id, boolean cosmetics) {
            this.id = id;
            this.cosmetics = cosmetics;
        }

        @Override public void initGui() {
            buttonList.clear();
            buttonList.add(new GuiButton(0, width / 2 - 100, 55, 200, 20,
                "Color: " + COLOR_NAMES[color[id] % COLOR_NAMES.length]));
            buttonList.add(new GuiButton(1, width / 2 - 100, 80, 200, 20,
                "Size: " + SIZES[size[id]] + "x"));
            buttonList.add(new GuiButton(2, width / 2 - 100, 105, 200, 20,
                "Style: " + styles(id)[style[id]]));
            buttonList.add(new GuiButton(3, width / 2 - 100, 130, 200, 20,
                "HUD Background: " + (background[id] ? "ON" : "OFF")));
            buttonList.add(new GuiButton(4, width / 2 - 100, 155, 200, 20,
                "Font: " + FONT_NAMES[font[id]]));
            if (id == SPRINT || id == ZOOM) {
                int code = id == SPRINT ? sprintKeyCode : zoomKeyCode;
                buttonList.add(new GuiButton(5, width / 2 - 100, 180, 200, 20,
                    "Key: " + Keyboard.getKeyName(code)));
            }
            buttonList.add(new GuiButton(6, width / 2 - 100, 215, 200, 20, "Done"));
        }

        @Override protected void actionPerformed(GuiButton button) {
            if (button.id == 0) color[id] = (color[id] + 1) % COLOR_NAMES.length;
            if (button.id == 1) size[id] = (size[id] + 1) % SIZES.length;
            if (button.id == 2) style[id] = (style[id] + 1) % 3;
            if (button.id == 3) background[id] = !background[id];
            if (button.id == 4) font[id] = (font[id] + 1) % FONT_NAMES.length;
            if (button.id == 5) { waitingForKey = true; return; }
            if (button.id == 6) {
                save();
                MC.displayGuiScreen(new Menu(cosmetics));
                return;
            }
            save();
            initGui();
        }

        @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
            if (waitingForKey) {
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    waitingForKey = false;
                    initGui();
                    return;
                }
                if (id == SPRINT) {
                    sprintKeyCode = keyCode;
                    sprintKey.setKeyCode(keyCode);
                } else if (id == ZOOM) {
                    zoomKeyCode = keyCode;
                    zoomKey.setKeyCode(keyCode);
                }
                KeyBinding.resetKeyBindingArrayAndHash();
                waitingForKey = false;
                save();
                initGui();
                return;
            }
            super.keyTyped(typedChar, keyCode);
        }

        @Override public void drawScreen(int mx, int my, float partial) {
            drawGradientRect(0, 0, width, height, 0xFF090713, 0xFF211039);
            drawRect(width / 2 - 125, 12, width / 2 + 125, height - 12, 0xE9110D20);
            drawCenteredString(fontRendererObj, "§lAVEOR CLIENT", width / 2, 23, 0xFFB98BFF);
            drawCenteredString(fontRendererObj, NAMES[id] + " OPTIONS", width / 2, 39, 0xFFE8D8FF);
            if (waitingForKey) drawCenteredString(fontRendererObj, "PRESS A KEY  (ESC TO CANCEL)", width / 2, 48, 0xFFFFD7FF);
            super.drawScreen(mx, my, partial);
        }

        @Override public void onGuiClosed() { save(); }
        @Override public boolean doesGuiPauseGame() { return false; }
    }
}
