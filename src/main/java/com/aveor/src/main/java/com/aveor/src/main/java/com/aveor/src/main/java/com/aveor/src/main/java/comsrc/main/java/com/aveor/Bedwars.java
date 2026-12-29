package com.aveor;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class Bedwars {
    static final int PVP = 1, HUD = 2, RENDER = 3, PERF = 4;

    enum W {
        SLOT1("Slot 1 Item", "First hotbar item", HUD),
        ARROWS("Arrow Counter", "Arrows left", HUD),
        GAPPLE("Gapple Counter", "Golden apples", HUD), FIREBALLS("Fireball Counter", "Fire charges", HUD),
        TNTS("TNT Counter", "TNT you carry", HUD), PEARLS("Pearl Counter", "Ender pearls", HUD),
        POTIONS("Potion Counter", "Potions you carry", HUD), BUCKETS("Water Counter", "Water buckets", HUD),
        DURABILITY("Held Durability", "Uses left on item", HUD), SLOTS("Free Slots", "Empty inventory slots", HUD),
        HELD("Held Item", "Name and count", HUD), LOW_HP("Low Health Alert", "Warns under 4 hearts", PVP),
        LOW_BLOCKS("Low Block Alert", "Warns under 16 blocks", PVP), LOW_FOOD("Low Hunger Alert", "Warns when hungry", PVP),
        BREAKING("Break Alert", "Item almost broken", PVP),
        FULL("Full Inventory Alert", "No free slots", PVP), TNT_NEAR("TNT Alert", "Lit TNT nearby", PVP),
        FIRE_NEAR("Fireball Alert", "Fireball nearby", PVP), BED("Bed Break Alert", "Big bed message", PVP),
         
        HITS("Hit Counter", "Hits this game", PVP), HEARTS("Health Number", "Exact health", PVP),
        BOW("Bow Charge", "Draw strength", PVP), KILLS("Kill Counter", "Your kills", PVP),
        DEATHS("Death Counter", "Your deaths", PVP), FINALS("Final Kill Feed", "Finals this game", PVP),
        BEDS("Bed Counter", "Beds destroyed", PVP), 
         ANGLE("Bridge Angle", "Yaw and pitch", HUD),
        BASE("Base Distance", "From your spawn", HUD), DEATHPOS("Last Death", "Where you died", HUD),
        TIMER("Game Timer", "Time in this world", HUD), 
         SERVER("Server IP", "Current server", HUD),
        PLAYERS("Player Count", "Players in tab", HUD), MEMORY("Memory", "RAM used", PERF),
         
        AUTOGG("Auto GG", "Says gg at the end", PVP), LOBBY("Lobby Key", "Key sends /l", PVP),
        REJOIN("Rejoin Key", "Key sends /rejoin", PVP), STAMPS("Chat Time", "Times on messages", HUD),
        NOJOIN("Quiet Joins", "Hides join spam", PERF), NOFIRE("No Fire Overlay", "Clear view on fire", RENDER),
        NOWATER("Clear Water", "No water overlay", RENDER), NOPUMPKIN("No Pumpkin Blur", "Clear view", RENDER),
        NOPORTAL("No Portal Effect", "Clear view", RENDER), NOBOSS("Hide Boss Bar", "Cleaner top", RENDER),
        NOFOOD("Hide Hunger Bar", "Cleaner bottom", RENDER), NOBOB("No View Bobbing", "Steady camera", RENDER),
        DAY("Always Day", "Bright sky, only you", RENDER), CLEAR("Clear Weather", "No rain", PERF),
        ICONS("Cosmetic Icons", "Equipped cosmetics on screen", HUD);

        final String title, desc;
        final int cat;
        boolean on;
        int color, x = -1, y = -1;

        W(String title, String desc, int cat) { this.title = title; this.desc = desc; this.cat = cat; }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    static Bedwars self;

    Bedwars() { self = this; }
    private final KeyBinding lobby = key("Lobby (/l)"), rejoin = key("Rejoin (/rejoin)");
    private Object world;
    private BlockPos base, death;
    private long start, lastHit, bedAt;
    private int combo, hits, kills, deaths, finals, beds, ticks;
    private double reach;
    private boolean bobbed, dead;

    private static KeyBinding key(String name) {
        KeyBinding k = new KeyBinding(name, 0, "Aveor Client");
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    private static File file() { return new File(Minecraft.getMinecraft().mcDataDir, "config/aveor-bedwars.properties"); }

    static void load() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(file())) { p.load(in); } catch (IOException ignored) { }
        for (W w : W.values()) {
            String[] v = p.getProperty(w.name(), (w == W.SLOT1 || w == W.ICONS) + ",0").split(",");
            w.on = Boolean.parseBoolean(v[0]);
            w.color = Integer.parseInt(v[1]) % AveorClient.COLOR_NAMES.length;
            if (v.length > 3) { w.x = Integer.parseInt(v[2]); w.y = Integer.parseInt(v[3]); }
        }
    }

    static void save() {
        Properties p = new Properties();
        for (W w : W.values()) p.setProperty(w.name(), w.on + "," + w.color + "," + w.x + "," + w.y);
        try (OutputStream out = new FileOutputStream(file())) { p.store(out, "Aveor"); }
        catch (IOException e) { e.printStackTrace(); }
    }

    static int rgb(W w) {
        if (w.color < AveorClient.COLORS.length) return AveorClient.COLORS[w.color];
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000F, .8F, 1F) & 0xFFFFFF;
    }


    private int count(Item item) {
        int n = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory)
            if (s != null && s.getItem() == item) n += s.stackSize;
        return n;
    }

    private int blocks() {
        int n = 0;
        for (net.minecraft.block.Block b : new net.minecraft.block.Block[] {Blocks.wool, Blocks.stained_hardened_clay,
                Blocks.planks, Blocks.end_stone, Blocks.obsidian, Blocks.stained_glass})
            n += count(Item.getItemFromBlock(b));
        return n;
    }

    private int free() {
        int n = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory) if (s == null) n++;
        return n;
    }

    private int left() {
        ItemStack s = mc.thePlayer.getHeldItem();
        return s == null || !s.isItemStackDamageable() ? -1 : s.getMaxDamage() - s.getItemDamage();
    }

    private boolean near(Class<?> type) {
        for (Entity e : mc.theWorld.loadedEntityList)
            if (type.isInstance(e) && mc.thePlayer.getDistanceToEntity(e) < 15) return true;
        return false;
    }

    String value(W w) {
        switch (w) {
            case ARROWS: return "Arrows: " + count(Items.arrow);
            case GAPPLE: return "Gapples: " + count(Items.golden_apple);
            case FIREBALLS: return "Fireballs: " + count(Items.fire_charge);
            case TNTS: return "TNT: " + count(Item.getItemFromBlock(Blocks.tnt));
            case PEARLS: return "Pearls: " + count(Items.ender_pearl);
            case POTIONS: return "Potions: " + count(Items.potionitem);
            case BUCKETS: return "Water: " + count(Items.water_bucket);
            case DURABILITY: return left() < 0 ? null : "Durability: " + left();
            case SLOTS: return "Free slots: " + free();
            case HELD:
                ItemStack s = mc.thePlayer.getHeldItem();
                return s == null ? null : s.getDisplayName() + " x" + s.stackSize;
            case HITS: return "Hits: " + hits;
            case HEARTS: return String.format("HP: %.1f", mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount());
            case BOW:
                ItemStack b = mc.thePlayer.getHeldItem();
                if (!mc.thePlayer.isUsingItem() || b == null || b.getItem() != Items.bow) return null;
                return "Bow: " + Math.min(100, mc.thePlayer.getItemInUseDuration() * 5) + "%";
            case KILLS: return "Kills: " + kills;
            case DEATHS: return "Deaths: " + deaths;
            case FINALS: return "Finals seen: " + finals;
            case BEDS: return "Beds destroyed: " + beds;
            case ANGLE: return String.format("Yaw %.1f  Pitch %.1f",
                MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw), mc.thePlayer.rotationPitch);
            case BASE: return base == null ? null : "Base: " + (int) Math.sqrt(mc.thePlayer.getDistanceSq(base)) + " blocks";
            case DEATHPOS: return death == null ? null : "Died: " + death.getX() + " " + death.getY() + " " + death.getZ();
            case TIMER:
                long t = (System.currentTimeMillis() - start) / 1000;
                return String.format("Time: %d:%02d", t / 60, t % 60);
            case SERVER: return mc.getCurrentServerData() == null ? "Singleplayer" : mc.getCurrentServerData().serverIP;
            case PLAYERS: return "Players: " + mc.getNetHandler().getPlayerInfoMap().size();
            case MEMORY:
                Runtime r = Runtime.getRuntime();
                return "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB";
            case SLOT1:
                ItemStack first = mc.thePlayer.inventory.mainInventory[0];
                return first == null ? null : "Slot 1: " + first.getDisplayName();
            default: return null;
        }
    }

    private String warning(W w) {
        switch (w) {
            case LOW_HP: return mc.thePlayer.getHealth() <= 8 ? "LOW HEALTH" : null;
            case LOW_BLOCKS: return blocks() < 16 ? "LOW BLOCKS" : null;
            case LOW_FOOD: return mc.thePlayer.getFoodStats().getFoodLevel() <= 6 ? "EAT SOMETHING" : null;
            case BREAKING: return left() >= 0 && left() < 10 ? "ITEM BREAKING" : null;
            case FULL: return free() == 0 ? "INVENTORY FULL" : null;
            case TNT_NEAR: return near(EntityTNTPrimed.class) ? "TNT NEARBY" : null;
            case FIRE_NEAR: return near(EntityFireball.class) ? "FIREBALL" : null;
            case BED: return System.currentTimeMillis() - bedAt < 4000 ? "A BED WAS DESTROYED" : null;
            default: return null;
        }
    }

    @SubscribeEvent
    public void draw(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.showDebugInfo) return;
        ScaledResolution res = e.resolution;
        int warn = res.getScaledHeight() / 2 + 14, y = 4, right = res.getScaledWidth() - 4, widest = 0;
        for (W w : W.values()) {
            if (!w.on) continue;
            if (w == W.ICONS) {
                int ix = w.x >= 0 ? w.x : 4, iy = w.x >= 0 ? w.y : res.getScaledHeight() - 40;
                for (int id : AveorClient.COSMETIC_IDS) {
                    if (!AveorClient.on[id]) continue;
                    ix = Math.min(ix, res.getScaledWidth() - 18);
                    net.minecraft.client.gui.Gui.drawRect(ix - 1, iy - 1, ix + 17, iy + 17, 0x90000000);
                    drawIcon(LabyScreen.icon(id), ix, iy, 1F);
                    ix += 19;
                }
                continue;
            }
            String alert = warning(w), line = value(w);
            if (alert != null) {
                TextFont.draw(alert, (res.getScaledWidth() - TextFont.width(alert)) / 2, warn, 0xFF5555);
                warn += 11;
            }
            if (line == null) continue;
            int width = TextFont.width(line), tx, ty;
            if (w.x >= 0) {
                tx = Math.min(w.x, res.getScaledWidth() - width - 2);
                ty = Math.min(w.y, res.getScaledHeight() - 10);
            } else {
                if (y > res.getScaledHeight() - 70) { y = 4; right -= widest + 8; widest = 0; }
                widest = Math.max(widest, width);
                tx = right - width;
                ty = y;
                y += 12;
            }
            net.minecraft.client.gui.Gui.drawRect(tx - 15, ty - 1, tx + width + 2, ty + 10, 0x90000000);
            drawIcon(icon(w), tx - 13, ty - 1, .65F);
            TextFont.draw(line, tx, ty, rgb(w));
        }
    }

    private void drawIcon(ItemStack stack, int x, int y, float scale) {
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(x, y, 0);
        net.minecraft.client.renderer.GlStateManager.scale(scale, scale, 1);
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        net.minecraft.client.renderer.GlStateManager.disableLighting();
        net.minecraft.client.renderer.GlStateManager.popMatrix();
    }

    static ItemStack icon(W w) {
        switch (w) {
            case ARROWS: return new ItemStack(Items.arrow);
            case GAPPLE: return new ItemStack(Items.golden_apple);
            case FIREBALLS: case FIRE_NEAR: case NOFIRE: return new ItemStack(Items.fire_charge);
            case TNTS: case TNT_NEAR: return new ItemStack(Blocks.tnt);
            case PEARLS: return new ItemStack(Items.ender_pearl);
            case POTIONS: return new ItemStack(Items.potionitem);
            case BUCKETS: case NOWATER: return new ItemStack(Items.water_bucket);
            case DURABILITY: case BREAKING: return new ItemStack(Items.iron_pickaxe);
            case SLOTS: case FULL: return new ItemStack(Blocks.chest);
            case SLOT1: case HELD: case KILLS: case HITS: return new ItemStack(Items.iron_sword);
            case LOW_HP: case HEARTS: return new ItemStack(Items.speckled_melon);
            case LOW_BLOCKS: return new ItemStack(Blocks.wool);
            case LOW_FOOD: case NOFOOD: return new ItemStack(Items.cooked_beef);
            case BED: case BEDS: case BASE: return new ItemStack(Items.bed);
            case BOW: return new ItemStack(Items.bow);
            case DEATHS: case DEATHPOS: return new ItemStack(Items.skull);
            case FINALS: return new ItemStack(Items.diamond_sword);
            case ANGLE: return new ItemStack(Items.compass);
            case TIMER: case STAMPS: return new ItemStack(Items.clock);
            case SERVER: case PLAYERS: return new ItemStack(Items.sign);
            case MEMORY: return new ItemStack(Items.redstone);
            case AUTOGG: case NOJOIN: return new ItemStack(Items.writable_book);
            case LOBBY: case REJOIN: return new ItemStack(Items.oak_door);
            case NOPUMPKIN: return new ItemStack(Blocks.pumpkin);
            case NOPORTAL: return new ItemStack(Blocks.obsidian);
            case NOBOSS: return new ItemStack(Items.nether_star);
            case NOBOB: return new ItemStack(Items.leather_boots);
            case DAY: return new ItemStack(Blocks.glowstone);
            case CLEAR: return new ItemStack(Blocks.glass);
            default: return new ItemStack(Items.diamond);
        }
    }

    // Mods that put text on screen, so the HUD editor can move them
    static boolean movable(W w) {
        switch (w) {
            case SLOT1: case ARROWS: case GAPPLE: case FIREBALLS: case TNTS: case PEARLS: case POTIONS:
            case BUCKETS: case DURABILITY: case SLOTS: case HELD: case HITS: case HEARTS: case BOW:
            case KILLS: case DEATHS: case FINALS: case BEDS: case ANGLE: case BASE: case DEATHPOS:
            case ICONS: case TIMER: case SERVER: case PLAYERS: case MEMORY: return true;
            default: return false;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) return;
        if (world != mc.theWorld) {
            world = mc.theWorld;
            start = System.currentTimeMillis();
            combo = hits = kills = deaths = finals = beds = ticks = 0;
            base = death = null;
        }
        if (++ticks == 60) base = new BlockPos(mc.thePlayer);
        if (mc.thePlayer.getHealth() <= 0 && !dead) death = new BlockPos(mc.thePlayer);
        dead = mc.thePlayer.getHealth() <= 0;
        if (mc.thePlayer.hurtTime > 0) combo = 0;
        while (lobby.isPressed()) if (W.LOBBY.on) mc.thePlayer.sendChatMessage("/l");
        while (rejoin.isPressed()) if (W.REJOIN.on) mc.thePlayer.sendChatMessage("/rejoin");
        if (W.NOBOB.on) { mc.gameSettings.viewBobbing = false; bobbed = true; }
        else if (bobbed) { mc.gameSettings.viewBobbing = true; bobbed = false; }
        if (W.DAY.on) mc.theWorld.setWorldTime(6000);
        if (W.CLEAR.on) mc.theWorld.setRainStrength(0);
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer) return;
        combo = System.currentTimeMillis() - lastHit < 3000 ? combo + 1 : 1;
        lastHit = System.currentTimeMillis();
        hits++;
        reach = mc.thePlayer.getDistanceToEntity(e.target);
    }

    @SubscribeEvent
    public void chat(ClientChatReceivedEvent e) {
        if (e.type == 2) return;
        String s = StringUtils.stripControlCodes(e.message.getUnformattedText());
        // Lines with ':' are player chat, so they are never counted
        if (s.indexOf(':') < 0) {
            String me = mc.getSession().getUsername();
            if (s.contains("BED DESTRUCTION")) { beds++; if (W.BED.on) bedAt = System.currentTimeMillis(); }
            if (s.contains("FINAL KILL")) finals++;
            if (s.startsWith(me + " ")) deaths++;
            else if (s.contains(" by " + me)) kills++;
            if (W.NOJOIN.on && (s.contains("has joined (") || s.endsWith("has quit!"))) e.setCanceled(true);
        }
        if (W.AUTOGG.on && s.trim().startsWith("1st Killer")) mc.thePlayer.sendChatMessage("gg");
        if (W.STAMPS.on)
            e.message = new ChatComponentText("\u00a77[" + new SimpleDateFormat("HH:mm").format(new Date()) + "] \u00a7r")
                .appendSibling(e.message);
    }

    @SubscribeEvent
    public void overlay(RenderBlockOverlayEvent e) {
        if (W.NOFIRE.on && e.overlayType == RenderBlockOverlayEvent.OverlayType.FIRE
                || W.NOWATER.on && e.overlayType == RenderBlockOverlayEvent.OverlayType.WATER) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hide(RenderGameOverlayEvent.Pre e) {
        if (W.NOPUMPKIN.on && e.type == RenderGameOverlayEvent.ElementType.HELMET
                || W.NOPORTAL.on && e.type == RenderGameOverlayEvent.ElementType.PORTAL
                || W.NOBOSS.on && e.type == RenderGameOverlayEvent.ElementType.BOSSHEALTH
                || W.NOFOOD.on && e.type == RenderGameOverlayEvent.ElementType.FOOD) e.setCanceled(true);
    }
}
