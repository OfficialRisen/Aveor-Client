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
        IRON("Iron Counter", "Iron you carry", HUD), GOLD("Gold Counter", "Gold you carry", HUD),
        DIAMOND("Diamond Counter", "Diamonds you carry", HUD), EMERALD("Emerald Counter", "Emeralds you carry", HUD),
        BLOCKS("Block Counter", "Building blocks left", HUD), ARROWS("Arrow Counter", "Arrows left", HUD),
        GAPPLE("Gapple Counter", "Golden apples", HUD), FIREBALLS("Fireball Counter", "Fire charges", HUD),
        TNTS("TNT Counter", "TNT you carry", HUD), PEARLS("Pearl Counter", "Ender pearls", HUD),
        POTIONS("Potion Counter", "Potions you carry", HUD), BUCKETS("Water Counter", "Water buckets", HUD),
        DURABILITY("Held Durability", "Uses left on item", HUD), SLOTS("Free Slots", "Empty inventory slots", HUD),
        HELD("Held Item", "Name and count", HUD), LOW_HP("Low Health Alert", "Warns under 4 hearts", PVP),
        LOW_BLOCKS("Low Block Alert", "Warns under 16 blocks", PVP), LOW_FOOD("Low Hunger Alert", "Warns when hungry", PVP),
        VOID("Void Warning", "Nothing below you", PVP), BREAKING("Break Alert", "Item almost broken", PVP),
        FULL("Full Inventory Alert", "No free slots", PVP), TNT_NEAR("TNT Alert", "Lit TNT nearby", PVP),
        FIRE_NEAR("Fireball Alert", "Fireball nearby", PVP), BED("Bed Break Alert", "Big bed message", PVP),
        COMBO("Combo Counter", "Hits in a row", PVP), REACH("Hit Distance", "Range of last hit", PVP),
        HITS("Hit Counter", "Hits this game", PVP), HEARTS("Health Number", "Exact health", PVP),
        BOW("Bow Charge", "Draw strength", PVP), KILLS("Kill Counter", "Your kills", PVP),
        DEATHS("Death Counter", "Your deaths", PVP), FINALS("Final Kill Feed", "Finals this game", PVP),
        BEDS("Bed Counter", "Beds destroyed", PVP), SPEED("Speedometer", "Blocks per second", HUD),
        DIRECTION("Direction HUD", "Way you face", HUD), ANGLE("Bridge Angle", "Yaw and pitch", HUD),
        BASE("Base Distance", "From your spawn", HUD), DEATHPOS("Last Death", "Where you died", HUD),
        TIMER("Game Timer", "Time in this world", HUD), CLOCK("Clock", "Real time", HUD),
        PING("Ping", "Your delay", HUD), SERVER("Server IP", "Current server", HUD),
        PLAYERS("Player Count", "Players in tab", HUD), MEMORY("Memory", "RAM used", PERF),
        EFFECTS("Potion Timers", "All active effects", HUD), KEYS("Keystrokes", "WASD and mouse", HUD),
        AUTOGG("Auto GG", "Says gg at the end", PVP), LOBBY("Lobby Key", "Key sends /l", PVP),
        REJOIN("Rejoin Key", "Key sends /rejoin", PVP), STAMPS("Chat Time", "Times on messages", HUD),
        NOJOIN("Quiet Joins", "Hides join spam", PERF), NOFIRE("No Fire Overlay", "Clear view on fire", RENDER),
        NOWATER("Clear Water", "No water overlay", RENDER), NOPUMPKIN("No Pumpkin Blur", "Clear view", RENDER),
        NOPORTAL("No Portal Effect", "Clear view", RENDER), NOBOSS("Hide Boss Bar", "Cleaner top", RENDER),
        NOFOOD("Hide Hunger Bar", "Cleaner bottom", RENDER), NOBOB("No View Bobbing", "Steady camera", RENDER),
        DAY("Always Day", "Bright sky, only you", RENDER), CLEAR("Clear Weather", "No rain", PERF),
        HAT("Cowboy Hat", "Cosmetic, press F5", RENDER);

        final String title, desc;
        final int cat;
        boolean on;
        int color;

        W(String title, String desc, int cat) { this.title = title; this.desc = desc; this.cat = cat; }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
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
            String[] v = p.getProperty(w.name(), (w.ordinal() < 5 || w == W.KEYS || w == W.VOID) + ",0").split(",");
            w.on = Boolean.parseBoolean(v[0]);
            w.color = Integer.parseInt(v[1]) % AveorClient.COLOR_NAMES.length;
        }
    }

    static void save() {
        Properties p = new Properties();
        for (W w : W.values()) p.setProperty(w.name(), w.on + "," + w.color);
        try (OutputStream out = new FileOutputStream(file())) { p.store(out, "Aveor"); }
        catch (IOException e) { e.printStackTrace(); }
    }

    private static int rgb(W w) {
        if (w.color < AveorClient.COLORS.length) return AveorClient.COLORS[w.color];
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000F, .8F, 1F) & 0xFFFFFF;
    }

    static int hatColor() { return W.HAT.color == 0 ? 0x333344 : rgb(W.HAT); }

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

    private boolean overVoid() {
        BlockPos p = new BlockPos(mc.thePlayer);
        for (int y = p.getY(); y >= 0; y--)
            if (!mc.theWorld.isAirBlock(new BlockPos(p.getX(), y, p.getZ()))) return false;
        return true;
    }

    private String value(W w) {
        switch (w) {
            case IRON: return "Iron: " + count(Items.iron_ingot);
            case GOLD: return "Gold: " + count(Items.gold_ingot);
            case DIAMOND: return "Diamonds: " + count(Items.diamond);
            case EMERALD: return "Emeralds: " + count(Items.emerald);
            case BLOCKS: return "Blocks: " + blocks();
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
            case COMBO: return "Combo: " + (System.currentTimeMillis() - lastHit < 3000 ? combo : 0);
            case REACH: return String.format("Hit distance: %.2f", reach);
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
            case SPEED:
                double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX, dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
                return String.format("Speed: %.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20);
            case DIRECTION: return "Facing: " + mc.thePlayer.getHorizontalFacing().getName();
            case ANGLE: return String.format("Yaw %.1f  Pitch %.1f",
                MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw), mc.thePlayer.rotationPitch);
            case BASE: return base == null ? null : "Base: " + (int) Math.sqrt(mc.thePlayer.getDistanceSq(base)) + " blocks";
            case DEATHPOS: return death == null ? null : "Died: " + death.getX() + " " + death.getY() + " " + death.getZ();
            case TIMER:
                long t = (System.currentTimeMillis() - start) / 1000;
                return String.format("Time: %d:%02d", t / 60, t % 60);
            case CLOCK: return new SimpleDateFormat("HH:mm").format(new Date());
            case PING:
                net.minecraft.client.network.NetworkPlayerInfo i = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
                return i == null ? null : "Ping: " + i.getResponseTime() + " ms";
            case SERVER: return mc.getCurrentServerData() == null ? "Singleplayer" : mc.getCurrentServerData().serverIP;
            case PLAYERS: return "Players: " + mc.getNetHandler().getPlayerInfoMap().size();
            case MEMORY:
                Runtime r = Runtime.getRuntime();
                return "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB";
            default: return null;
        }
    }

    private String warning(W w) {
        switch (w) {
            case LOW_HP: return mc.thePlayer.getHealth() <= 8 ? "LOW HEALTH" : null;
            case LOW_BLOCKS: return blocks() < 16 ? "LOW BLOCKS" : null;
            case LOW_FOOD: return mc.thePlayer.getFoodStats().getFoodLevel() <= 6 ? "EAT SOMETHING" : null;
            case VOID: return overVoid() ? "VOID BELOW" : null;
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
        int right = res.getScaledWidth() - 4, y = 18, widest = 0, warn = res.getScaledHeight() / 2 + 14;
        for (W w : W.values()) {
            if (!w.on) continue;
            String alert = warning(w);
            if (alert != null) {
                mc.fontRendererObj.drawStringWithShadow(alert,
                    (res.getScaledWidth() - mc.fontRendererObj.getStringWidth(alert)) / 2, warn, 0xFF5555);
                warn += 11;
            }
            List<String> lines = new ArrayList<String>();
            if (w == W.EFFECTS) {
                for (PotionEffect p : mc.thePlayer.getActivePotionEffects())
                    lines.add(StatCollector.translateToLocal(p.getEffectName()) + " " + Potion.getDurationString(p));
            } else if (value(w) != null) lines.add(value(w));
            for (String s : lines) {
                if (y > res.getScaledHeight() - 90) { y = 18; right -= widest + 8; widest = 0; }
                int width = mc.fontRendererObj.getStringWidth(s);
                widest = Math.max(widest, width);
                mc.fontRendererObj.drawStringWithShadow(s, right - width, y, rgb(w));
                y += 11;
            }
        }
        if (W.KEYS.on) {
            int x = res.getScaledWidth() / 2 + 100, ky = res.getScaledHeight() - 66;
            net.minecraft.client.settings.GameSettings g = mc.gameSettings;
            cap(x + 22, ky, 20, "W", g.keyBindForward);
            cap(x, ky + 22, 20, "A", g.keyBindLeft);
            cap(x + 22, ky + 22, 20, "S", g.keyBindBack);
            cap(x + 44, ky + 22, 20, "D", g.keyBindRight);
            cap(x, ky + 44, 31, "LMB", g.keyBindAttack);
            cap(x + 33, ky + 44, 31, "RMB", g.keyBindUseItem);
        }
    }

    private void cap(int x, int y, int w, String s, KeyBinding k) {
        boolean down = k.isKeyDown();
        net.minecraft.client.gui.Gui.drawRect(x, y, x + w, y + 20, down ? 0xC0000000 | rgb(W.KEYS) : 0x80000000);
        mc.fontRendererObj.drawString(s, x + (w - mc.fontRendererObj.getStringWidth(s)) / 2, y + 6, down ? 0 : 0xFFFFFF);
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
