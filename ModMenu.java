package client.lite;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Mouse;

public class ModMenu extends GuiScreen {
    private static final int W = 98, H = 66, GAP = 4, TOP = 46;
    private static final String[] TABS = {"Mods", "HUD", "Cosmetics"};
    private static int tab;

    static final class Tile {
        String title;
        Item icon;
        Hud.Widget widget;
        Extras.Toggle toggle;
        int special;

        boolean on() {
            if (widget != null) return widget.on;
            if (toggle != null) return toggle.on;
            return special == 1 ? LiteClient.sprint : LiteClient.fullbright;
        }

        void flip() {
            if (widget != null) {
                widget.on = !widget.on;
                widget.save();
            } else if (toggle != null) toggle.flip();
            else if (special == 1) LiteClient.setSprint(!LiteClient.sprint);
            else LiteClient.setFullbright(!LiteClient.fullbright);
        }
    }

    private final List<Tile> tiles = new ArrayList<Tile>();
    private int scroll;

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(1, width / 2 - 75, height - 24, 150, 20, "Move HUD"));
        build();
    }

    private void build() {
        tiles.clear();
        scroll = 0;
        if (tab == 0) {
            add("Full Bright", Items.glowstone_dust).special = 2;
            add("Toggle Sprint", Items.leather_boots).special = 1;
            for (Extras.Toggle t : Extras.Toggle.values()) {
                if (t.cosmetic() || t == Extras.Toggle.SB_BG || t == Extras.Toggle.SB_NUMBERS) continue;
                add(t.title, icon(t)).toggle = t;
            }
        } else if (tab == 1) {
            for (Hud.Widget w : Hud.Widget.values()) {
                String n = w.name();
                add(n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT), icon(w)).widget = w;
            }
        } else {
            Item[] icons = {Items.leather_helmet, Items.gold_nugget, Items.banner, Items.painting, Items.feather,
                    Items.slime_ball, Items.blaze_powder};
            int i = 0;
            for (Extras.Toggle t : Extras.Toggle.values())
                if (t.cosmetic()) add(t.title, icons[i++]).toggle = t;
        }
    }

    private Tile add(String title, Item icon) {
        Tile t = new Tile();
        t.title = title;
        t.icon = icon;
        tiles.add(t);
        return t;
    }

    private static Item icon(Extras.Toggle t) {
        switch (t) {
            case CROSSHAIR: return Items.arrow;
            case OUTLINE: return Item.getItemFromBlock(Blocks.glass);
            case LOW_HEALTH: return Items.golden_apple;
            case CHAT: return Items.writable_book;
            case TNT: return Item.getItemFromBlock(Blocks.tnt);
            case HITMARKER: return Items.iron_sword;
            case HITCOLOR: return Items.dye;
            case PARTICLES: return Items.nether_star;
            case DURABILITY: return Item.getItemFromBlock(Blocks.anvil);
            case BLUR: return Items.feather;
            case SMART_DC: return Items.oak_door;
            case SNEAK: return Items.chainmail_boots;
            case DAY: return Items.clock;
            case WEATHER: return Items.water_bucket;
            case LOWFIRE: return Items.flint_and_steel;
            case PHYSICS: return Items.diamond;
            case FREELOOK: return Items.ender_eye;
            case CINEMATIC: return Items.spider_eye;
            default: return Items.compass;
        }
    }

    private static Item icon(Hud.Widget w) {
        switch (w) {
            case CPS: return Items.stick;
            case PING: return Items.redstone;
            case COORDS: return Items.map;
            case FACING: return Items.compass;
            case BIOME: return Item.getItemFromBlock(Blocks.sapling);
            case CLOCK: case PLAYTIME: case TIME: case DATE: return Items.clock;
            case KEYSTROKES: return Item.getItemFromBlock(Blocks.stone_button);
            case ARMOR: return Items.iron_chestplate;
            case POTIONS: return Items.potionitem;
            case ARROWS: return Items.arrow;
            case HEALTH: return Items.golden_apple;
            case SERVER: case PLAYERS: return Items.name_tag;
            case SCOREBOARD: return Items.sign;
            case WATERMARK: return Items.nether_star;
            case HELD: case REACH: case COMBO: return Items.iron_sword;
            default: return Items.paper;
        }
    }

    private int columns() {
        return Math.max(1, Math.min(4, (width - 20) / (W + GAP)));
    }

    private int tileX(int i) {
        return width / 2 - (columns() * (W + GAP) - GAP) / 2 + i % columns() * (W + GAP);
    }

    private int tileY(int i) {
        return TOP + (i / columns() - scroll) * (H + GAP);
    }

    private boolean visible(int i) {
        return tileY(i) >= TOP && tileY(i) + H <= height - 28;
    }

    private void drawItem(Item item, int x, int y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1F);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemIntoGUI(new ItemStack(item), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawRect(0, 0, width, height, 0xC014161F);
        fontRendererObj.drawStringWithShadow("Aveor Client", width - fontRendererObj.getStringWidth("Aveor Client") - 6, 6, 0xFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int x = width / 2 - 135 + i * 90;
            drawRect(x, 20, x + 88, 40, i == tab ? 0xFF2F55F0 : 0xFF1C202C);
            if (i == 2) {
                drawItem(Items.diamond_chestplate, x + 4, 22, 1F);
                drawCenteredString(fontRendererObj, TABS[i], x + 52, 26, 0xFFFFFF);
            } else drawCenteredString(fontRendererObj, TABS[i], x + 44, 26, 0xFFFFFF);
        }
        for (int i = 0; i < tiles.size(); i++) {
            if (!visible(i)) continue;
            Tile t = tiles.get(i);
            int x = tileX(i), y = tileY(i);
            boolean hover = mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + H;
            drawRect(x, y, x + W, y + H, hover ? 0xFF6B7390 : 0xFF2E3344);
            drawRect(x + 1, y + 1, x + W - 1, y + H - 1, 0xFF1C202C);
            if (t.widget == Hud.Widget.CPS) drawCenteredString(fontRendererObj, "CPS : 1 : 1", x + W / 2, y + 14, 0x55FFFF);
            else if (t.widget == Hud.Widget.FPS) drawCenteredString(fontRendererObj, "999 FPS", x + W / 2, y + 14, 0x55FF55);
            else drawItem(t.icon, x + W / 2 - 12, y + 6, 1.5F);
            String title = fontRendererObj.trimStringToWidth(t.title, W - 4);
            drawCenteredString(fontRendererObj, title, x + W / 2, y + 36, 0xE6E8F0);
            drawRect(x + 1, y + 49, x + W - 1, y + H - 1, t.on() ? 0xFF2F55F0 : 0xFF0C0E14);
            drawCenteredString(fontRendererObj, t.on() ? "ON" : "OFF", x + W / 2, y + 54, t.on() ? 0xFFFFFF : 0x9AA0B4);
        }
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) return;
        for (int i = 0; i < TABS.length; i++) {
            int x = width / 2 - 135 + i * 90;
            if (mouseX >= x && mouseX < x + 88 && mouseY >= 20 && mouseY < 40) {
                tab = i;
                build();
                return;
            }
        }
        for (int i = 0; i < tiles.size(); i++) {
            int x = tileX(i), y = tileY(i);
            if (!visible(i) || mouseX < x || mouseX >= x + W || mouseY < y || mouseY >= y + H) continue;
            if (mouseY >= y + 49) tiles.get(i).flip();
            else mc.displayGuiScreen(new ModOptions(this, tiles.get(i)));
            return;
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 1) mc.displayGuiScreen(new HudEditor());
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int rows = (tiles.size() + columns() - 1) / columns();
        int shown = Math.max(1, (height - 28 - TOP + GAP) / (H + GAP));
        scroll = Math.max(0, Math.min(Math.max(0, rows - shown), scroll + (wheel > 0 ? -1 : 1)));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
