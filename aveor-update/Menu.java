package com.aveor;

import java.io.IOException;
import java.util.*;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import static com.aveor.AveorClient.*;

public class Menu extends GuiScreen {
    private static final String[] TABS = {"All", "PvP", "HUD", "Render", "Performance"};
    private static final String[] TILES = {"WINGS", "CAPES", "HATS", "PETS"};
    private static final int PURPLE = 0xFF9B5CF6, CARD = 0xF0262236;
    private static int tab, scroll;
    private GuiTextField search;
    private int left, panel;

    Menu() { }

    Menu(boolean cosmetics) { }

    @Override
    public void initGui() {
        panel = Math.min(width - 12, 420);
        left = (width - panel) / 2;
        search = new GuiTextField(0, fontRendererObj, left + 8, 72, 110, 14);
        Keyboard.enableRepeatEvents(true);
    }

    // Mods are Integer ids from the first version, or Bedwars.W entries
    private List<Object> shown() {
        List<Object> all = new ArrayList<Object>(), out = new ArrayList<Object>();
        for (int i = 0; i < CHEST; i++) all.add(i);
        all.add(CHEST);
        all.addAll(Arrays.asList(Bedwars.W.values()));
        String q = search.getText().toLowerCase();
        for (Object o : all)
            if ((tab == 0 || tab == category(o)) && title(o).toLowerCase().contains(q)) out.add(o);
        return out;
    }

    private static int category(Object o) {
        if (o instanceof Bedwars.W) return ((Bedwars.W) o).cat;
        int i = (Integer) o;
        if (i == SPRINT || i == SNEAK || i == CROSS || i == HIT || i == TNT || i == BLOCK) return Bedwars.PVP;
        return i <= ARMOR ? Bedwars.HUD : Bedwars.RENDER;
    }

    private static String title(Object o) { return o instanceof Bedwars.W ? ((Bedwars.W) o).title : NAMES[(Integer) o]; }

    private static boolean enabled(Object o) { return o instanceof Bedwars.W ? ((Bedwars.W) o).on : on[(Integer) o]; }

    private int cardW() { return (panel - 24) / 3; }

    private int rows() { return Math.max(1, (height - 96) / 38); }

    @Override
    public void drawScreen(int mx, int my, float t) {
        drawRect(left, 4, left + panel, height - 4, 0xF01A1728);
        drawCenteredString(fontRendererObj, "\u00a7lAVEOR \u00a7d\u00a7lCLIENT", width / 2, 10, 0xFFFFFF);
        drawRect(left + 30, 21, left + panel - 30, 22, PURPLE);
        int tw = (panel - 16) / 4;
        boolean[] active = {on[WINGS], on[CAPE1] || on[CAPE2], Bedwars.W.HAT.on, on[CUBE] || on[CHICK]};
        for (int i = 0; i < 4; i++) {
            int x = left + 8 + i * tw;
            drawRect(x + 2, 27, x + tw - 2, 66, active[i] ? 0xFF4B2E83 : CARD);
            drawCenteredString(fontRendererObj, TILES[i], x + tw / 2, 36, 0xFFFFFF);
            drawCenteredString(fontRendererObj, active[i] ? "equipped" : "click", x + tw / 2, 50, 0xAAAAAA);
        }
        search.drawTextBox();
        if (search.getText().isEmpty()) fontRendererObj.drawString("Search mods...", left + 12, 75, 0x777777);
        int x = left + 126;
        for (int i = 0; i < TABS.length; i++) {
            int w = fontRendererObj.getStringWidth(TABS[i]);
            fontRendererObj.drawString(TABS[i], x, 75, i == tab ? 0xFFFFFF : 0x999999);
            if (i == tab) drawRect(x, 86, x + w, 87, PURPLE);
            x += w + 12;
        }
        List<Object> list = shown();
        scroll = Math.max(0, Math.min(scroll, (list.size() + 2) / 3 - rows()));
        for (int n = scroll * 3; n < list.size() && n < (scroll + rows()) * 3; n++) {
            Object o = list.get(n);
            int cx = left + 8 + n % 3 * (cardW() + 4), cy = 92 + (n / 3 - scroll) * 38;
            drawRect(cx, cy, cx + cardW(), cy + 35, CARD);
            small(title(o), cx + 5, cy + 6, 0xFFFFFF, cardW() - 34);
            small(o instanceof Bedwars.W ? ((Bedwars.W) o).desc : "Right click for options", cx + 5, cy + 22, 0x999999, cardW() - 8);
            boolean e = enabled(o);
            int sx = cx + cardW() - 25;
            drawRect(sx, cy + 5, sx + 20, cy + 15, e ? PURPLE : 0xFF555566);
            drawRect(sx + (e ? 11 : 1), cy + 6, sx + (e ? 19 : 9), cy + 14, 0xFFFFFFFF);
        }
    }

    private void small(String s, int x, int y, int color, int max) {
        float k = Math.min(0.8F, (float) max / fontRendererObj.getStringWidth(s));
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(k, k, 1);
        fontRendererObj.drawString(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        search.mouseClicked(mx, my, button);
        int tw = (panel - 16) / 4;
        if (my >= 27 && my < 66 && mx >= left + 8 && mx < left + 8 + tw * 4) {
            cosmetic((mx - left - 8) / tw, button);
            return;
        }
        int x = left + 126;
        for (int i = 0; i < TABS.length; i++) {
            int w = fontRendererObj.getStringWidth(TABS[i]);
            if (my >= 72 && my < 89 && mx >= x && mx < x + w) { tab = i; scroll = 0; }
            x += w + 12;
        }
        List<Object> list = shown();
        for (int n = scroll * 3; n < list.size() && n < (scroll + rows()) * 3; n++) {
            int cx = left + 8 + n % 3 * (cardW() + 4), cy = 92 + (n / 3 - scroll) * 38;
            if (mx < cx || mx >= cx + cardW() || my < cy || my >= cy + 35) continue;
            Object o = list.get(n);
            if (o instanceof Bedwars.W) {
                Bedwars.W w = (Bedwars.W) o;
                if (button == 1) w.color = (w.color + 1) % COLOR_NAMES.length;
                else w.on = !w.on;
            } else if (button == 1) mc.displayGuiScreen(new AveorClient.Options((Integer) o, false));
            else on[(Integer) o] = !on[(Integer) o];
        }
    }

    // Left click cycles through the items in a tile, right click changes color
    private void cosmetic(int tile, int button) {
        if (tile == 2) {
            if (button == 1) Bedwars.W.HAT.color = (Bedwars.W.HAT.color + 1) % COLOR_NAMES.length;
            else Bedwars.W.HAT.on = !Bedwars.W.HAT.on;
            return;
        }
        int a = tile == 0 ? WINGS : tile == 1 ? CAPE1 : CUBE;
        int b = tile == 0 ? WINGS : tile == 1 ? CAPE2 : CHICK;
        if (button == 1) {
            mc.displayGuiScreen(new AveorClient.Options(on[b] ? b : a, false));
        } else if (a == b) on[a] = !on[a];
        else if (on[a]) { on[a] = false; on[b] = true; }
        else if (on[b]) on[b] = false;
        else on[a] = true;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (search.textboxKeyTyped(c, key)) scroll = 0;
        else super.keyTyped(c, key);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll += wheel > 0 ? -1 : 1;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        AveorClient.save();
        Bedwars.save();
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
