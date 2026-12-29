package client.lite;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import java.util.Date;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;

final class Hud {
    private static final long START = System.currentTimeMillis();

    enum Widget {
        FPS(4, 4), CPS(4, 16), PING(4, 28), COORDS(4, 40), FACING(4, 52), BIOME(4, 64),
        CLOCK(4, 76), MEMORY(4, 88), KEYSTROKES(4, 104), ARMOR(4, 172), POTIONS(90, 4),
        DATE(160, 4), PLAYTIME(160, 16), SERVER(160, 28), PLAYERS(160, 40), SPEED(160, 52), HELD(160, 64),
        ARROWS(160, 76), TIME(160, 88), MOON(160, 100), LIGHT(160, 112), LOOKING(160, 124), HEALTH(160, 136),
        REACH(160, 148), COMBO(160, 160), SPRINT(160, 172), SCOREBOARD(-1, 60), WATERMARK(-1, 4);

        int x, y, width = 40, height = 10;
        boolean on = true, background, shadow = true, brackets;
        int color;
        float scale = 1F;

        Widget(int x, int y) { this.x = x; this.y = y; }

        void save() {
            LiteClient.cfg.get("hud", name() + ".x", x).set(x);
            LiteClient.cfg.get("hud", name() + ".y", y).set(y);
            LiteClient.cfg.get("hud", name() + ".on", true).set(on);
            LiteClient.cfg.get("hud", name() + ".bg", false).set(background);
            LiteClient.cfg.get("hud", name() + ".shadow", true).set(shadow);
            LiteClient.cfg.get("hud", name() + ".brackets", false).set(brackets);
            LiteClient.cfg.get("hud", name() + ".color", 0).set(color);
            LiteClient.cfg.get("hud", name() + ".scale", 1.0).set(scale);
            LiteClient.cfg.save();
        }
    }

    static void load() {
        for (Widget w : Widget.values()) {
            w.x = LiteClient.cfg.get("hud", w.name() + ".x", w.x).getInt();
            w.y = LiteClient.cfg.get("hud", w.name() + ".y", w.y).getInt();
            w.on = LiteClient.cfg.get("hud", w.name() + ".on", true).getBoolean();
            w.background = LiteClient.cfg.get("hud", w.name() + ".bg", false).getBoolean();
            w.shadow = LiteClient.cfg.get("hud", w.name() + ".shadow", true).getBoolean();
            w.brackets = LiteClient.cfg.get("hud", w.name() + ".brackets", false).getBoolean();
            w.color = LiteClient.cfg.get("hud", w.name() + ".color", 0).getInt();
            w.scale = (float) LiteClient.cfg.get("hud", w.name() + ".scale", 1.0).getDouble();
        }
    }

    static void draw(boolean editing) {
        if (LiteClient.mc.thePlayer == null) return;
        for (Widget w : Widget.values()) {
            if (!w.on) continue;
            GlStateManager.color(1F, 1F, 1F, 1F);
            if (w.x < 0)
                w.x = new net.minecraft.client.gui.ScaledResolution(LiteClient.mc).getScaledWidth() - (w == Widget.SCOREBOARD ? 110 : 70);
            GlStateManager.pushMatrix();
            GlStateManager.translate(w.x, w.y, 0);
            GlStateManager.scale(w.scale, w.scale, 1F);
            GlStateManager.translate(-w.x, -w.y, 0);
            if (w.background) Gui.drawRect(w.x - 2, w.y - 2, w.x + w.width + 2, w.y + w.height, 0x80000000);
            GlStateManager.color(1F, 1F, 1F, 1F);
            if (w == Widget.KEYSTROKES) keys(w);
            else if (w == Widget.ARMOR) armor(w);
            else if (w == Widget.POTIONS) potions(w, editing);
            else if (w == Widget.SCOREBOARD) scoreboard(w, editing);
            else text(w, value(w));
            if (editing) Gui.drawRect(w.x - 2, w.y - 2, w.x + w.width + 2, w.y + w.height,
                    0x30FFFFFF);
            GlStateManager.popMatrix();
        }
    }

    static final int COLOR_COUNT = Setting.COLOR_NAMES.length;

    private static int color(Widget w) {
        return Setting.rgb(w.color);
    }

    private static void string(Widget w, String s, int x, int y) {
        LiteClient.mc.fontRendererObj.drawString(s, x, y, color(w), w.shadow);
    }

    private static String value(Widget w) {
        BlockPos pos = new BlockPos(LiteClient.mc.thePlayer);
        switch (w) {
            case FPS: return "FPS : " + net.minecraft.client.Minecraft.getDebugFPS() + " FPS";
            case WATERMARK: return "Aveor Client";
            case CPS: return "CPS : " + LiteClient.cps(LiteClient.left) + " : " + LiteClient.cps(LiteClient.right);
            case PING:
                NetworkPlayerInfo info = LiteClient.mc.getNetHandler().getPlayerInfo(LiteClient.mc.thePlayer.getUniqueID());
                return "Ping: " + (info == null ? "?" : info.getResponseTime() + " ms");
            case COORDS:
                String gapText = Setting.COORD_LAYOUT.get() == 1 ? "\n" : "  ";
                return "X: " + pos.getX() + gapText + "Y: " + pos.getY() + gapText + "Z: " + pos.getZ();
            case FACING: return "Facing: " + LiteClient.mc.thePlayer.getHorizontalFacing().getName();
            case BIOME: return "Biome: " + LiteClient.mc.theWorld.getBiomeGenForCoords(pos).biomeName;
            case CLOCK:
                return new SimpleDateFormat(Setting.CLOCK_FORMAT.get() == 0 ? "HH:mm:ss" : "h:mm:ss a").format(new Date());
            case MEMORY:
                Runtime r = Runtime.getRuntime();
                return "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB";
            case DATE: return new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            case PLAYTIME:
                long s = (System.currentTimeMillis() - START) / 1000;
                return String.format("Played: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
            case SERVER:
                return "Server: " + (LiteClient.mc.getCurrentServerData() == null ? "Singleplayer"
                        : LiteClient.mc.getCurrentServerData().serverIP);
            case PLAYERS: return "Players: " + LiteClient.mc.getNetHandler().getPlayerInfoMap().size();
            case SPEED:
                double dx = LiteClient.mc.thePlayer.posX - LiteClient.mc.thePlayer.prevPosX;
                double dz = LiteClient.mc.thePlayer.posZ - LiteClient.mc.thePlayer.prevPosZ;
                return String.format("Speed: %.2f b/s", Math.sqrt(dx * dx + dz * dz) * 20);
            case HELD:
                ItemStack held = LiteClient.mc.thePlayer.getHeldItem();
                if (held == null || !held.isItemStackDamageable()) return "Held: -";
                int remaining = held.getMaxDamage() - held.getItemDamage();
                return "Held: " + remaining + (remaining * 10 < held.getMaxDamage() ? " LOW!" : "");
            case ARROWS:
                int arrows = 0;
                for (ItemStack st : LiteClient.mc.thePlayer.inventory.mainInventory)
                    if (st != null && st.getItem() == Items.arrow) arrows += st.stackSize;
                return "Arrows: " + arrows;
            case TIME:
                long t = (LiteClient.mc.theWorld.getWorldTime() + 6000) % 24000;
                return String.format("World time: %02d:%02d", t / 1000, t % 1000 * 60 / 1000);
            case MOON: return "Moon phase: " + (LiteClient.mc.theWorld.getMoonPhase() + 1) + "/8";
            case LIGHT: return "Light: " + LiteClient.mc.theWorld.getLight(pos);
            case LOOKING:
                MovingObjectPosition m = LiteClient.mc.objectMouseOver;
                if (m == null || m.typeOfHit == MovingObjectPosition.MovingObjectType.MISS) return "Looking at: -";
                if (m.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY)
                    return "Looking at: " + m.entityHit.getName();
                return "Looking at: " + LiteClient.mc.theWorld.getBlockState(m.getBlockPos()).getBlock().getLocalizedName();
            case HEALTH:
                return String.format("HP: %.1f (+%.1f)  Sat: %.1f", LiteClient.mc.thePlayer.getHealth(),
                        LiteClient.mc.thePlayer.getAbsorptionAmount(),
                        LiteClient.mc.thePlayer.getFoodStats().getSaturationLevel());
            case REACH: return String.format("Reach: %.2f", Extras.reach);
            case COMBO: return "Combo: " + Extras.combo;
            case SPRINT: return "Sprint: " + (LiteClient.sprint ? "toggled" : "normal");
            default: return "";
        }
    }

    private static void text(Widget w, String s) {
        int widest = 0, line = 0;
        for (String part : s.split("\n")) {
            if (w.brackets) part = "[" + part + "]";
            widest = Math.max(widest, LiteClient.mc.fontRendererObj.getStringWidth(part));
            string(w, part, w.x, w.y + line++ * 10);
        }
        w.width = widest;
        w.height = line * 10;
    }

    private static void key(int x, int y, int width, String label, KeyBinding bind) {
        boolean down = bind.isKeyDown();
        Gui.drawRect(x, y, x + width, y + 20, down ? 0xC0000000 | Setting.KEY_COLOR.color() : 0x80000000);
        LiteClient.mc.fontRendererObj.drawString(label,
                x + (width - LiteClient.mc.fontRendererObj.getStringWidth(label)) / 2, y + 6,
                down ? 0x000000 : Setting.rgb(Widget.KEYSTROKES.color));
    }

    private static void keys(Widget w) {
        net.minecraft.client.settings.GameSettings g = LiteClient.mc.gameSettings;
        w.width = 64;
        w.height = 66;
        key(w.x + 22, w.y, 20, "W", g.keyBindForward);
        key(w.x, w.y + 22, 20, "A", g.keyBindLeft);
        key(w.x + 22, w.y + 22, 20, "S", g.keyBindBack);
        key(w.x + 44, w.y + 22, 20, "D", g.keyBindRight);
        key(w.x, w.y + 44, 31, "LMB", g.keyBindAttack);
        key(w.x + 33, w.y + 44, 31, "RMB", g.keyBindUseItem);
    }

    private static void armor(Widget w) {
        w.width = 48;
        w.height = 72;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = LiteClient.mc.thePlayer.inventory.armorInventory[3 - i];
            if (stack == null) continue;
            int y = w.y + i * 18;
            RenderHelper.enableGUIStandardItemLighting();
            LiteClient.mc.getRenderItem().renderItemAndEffectIntoGUI(stack, w.x, y);
            RenderHelper.disableStandardItemLighting();
            if (stack.isItemStackDamageable() && Setting.ARMOR_TEXT.get() == 1)
                string(w, String.valueOf(stack.getMaxDamage() - stack.getItemDamage()), w.x + 20, y + 4);
        }
    }

    private static void scoreboard(Widget w, boolean editing) {
        ScoreObjective objective = Tweaks.hidden != null ? Tweaks.hidden : Tweaks.sidebar();
        if (objective == null) {
            w.width = 80;
            w.height = 10;
            if (editing) string(w, "Scoreboard", w.x, w.y);
            return;
        }
        Scoreboard board = objective.getScoreboard();
        List<Score> scores = new ArrayList<Score>();
        for (Score s : board.getSortedScores(objective))
            if (s.getPlayerName() != null && !s.getPlayerName().startsWith("#")) scores.add(s);
        if (scores.size() > 15) scores = scores.subList(scores.size() - 15, scores.size());

        boolean numbers = !Extras.Toggle.SB_NUMBERS.on;
        List<String> names = new ArrayList<String>();
        int width = LiteClient.mc.fontRendererObj.getStringWidth(objective.getDisplayName());
        for (Score s : scores) {
            String name = ScorePlayerTeam.formatPlayerName(board.getPlayersTeam(s.getPlayerName()), s.getPlayerName());
            names.add(name);
            int extra = numbers ? LiteClient.mc.fontRendererObj.getStringWidth(": " + s.getScorePoints()) : 0;
            width = Math.max(width, LiteClient.mc.fontRendererObj.getStringWidth(name) + extra);
        }
        w.width = width + 4;
        w.height = (scores.size() + 1) * 9 + 1;
        if (Extras.Toggle.SB_BG.on) Gui.drawRect(w.x, w.y, w.x + w.width, w.y + w.height, 0x60000000);
        LiteClient.mc.fontRendererObj.drawString(objective.getDisplayName(),
                w.x + (w.width - LiteClient.mc.fontRendererObj.getStringWidth(objective.getDisplayName())) / 2,
                w.y + 1, 0xFFFFFF);
        for (int i = 0; i < scores.size(); i++) {
            int y = w.y + (scores.size() - i) * 9 + 1;
            LiteClient.mc.fontRendererObj.drawString(names.get(i), w.x + 2, y, 0xFFFFFF);
            if (numbers) {
                String points = String.valueOf(scores.get(i).getScorePoints());
                LiteClient.mc.fontRendererObj.drawString(points,
                        w.x + w.width - 2 - LiteClient.mc.fontRendererObj.getStringWidth(points), y, 0xFF5555);
            }
        }
    }

    private static void potions(Widget w, boolean editing) {
        int y = w.y, widest = 40;
        for (PotionEffect p : LiteClient.mc.thePlayer.getActivePotionEffects()) {
            String s = I18n.format(p.getEffectName()) + " " + (p.getAmplifier() + 1) + "  " + Potion.getDurationString(p);
            string(w, s, w.x, y);
            widest = Math.max(widest, LiteClient.mc.fontRendererObj.getStringWidth(s));
            y += 10;
        }
        if (y == w.y && editing) LiteClient.mc.fontRendererObj.drawStringWithShadow("Potions", w.x, y, 0xAAAAAA);
        w.width = widest;
        w.height = Math.max(10, y - w.y);
    }
}
