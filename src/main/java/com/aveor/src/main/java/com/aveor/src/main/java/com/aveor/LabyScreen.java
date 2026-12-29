package com.aveor;

import java.io.IOException;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import static com.aveor.AveorClient.*;

public class LabyScreen extends GuiScreen {
    private static final String[] TABS = {"Mods", "Cosmetics", "HUD Editor", "Settings"};
    private static final int W = 700, H = 420, CARD = 0xFF181A20, EDGE = 0xFF2A2E38, BLUE = 0xFF2B7FFF;
    private static final float[] slide = new float[256];

    // Shows this screen wherever the old menu would have opened
    public static class Swap {
        @SubscribeEvent
        public void open(GuiOpenEvent e) {
            if (e.gui == null || !e.gui.getClass().getName().equals("com.aveor.AveorClient$Menu")) return;
            boolean cosmetics = false;
            try {
                Field f = e.gui.getClass().getDeclaredField("cosmetics");
                f.setAccessible(true);
                cosmetics = f.getBoolean(e.gui);
            } catch (Exception ignored) { }
            e.gui = new LabyScreen(e.gui, cosmetics ? 1 : 0);
        }
    }

    private int group;
    private final GuiScreen origin;
    private int tab, scroll, dragX = -1;
    private String query = "";
    private float k = 1, ox, oy, turn = 160;

    LabyScreen(GuiScreen origin, int tab) {
        this.origin = origin;
        this.tab = tab;
    }

    @Override
    public void initGui() {
        k = Math.min((width - 8F) / W, (height - 8F) / H);
        ox = (width - W * k) / 2;
        oy = (height - H * k) / 2;
        Keyboard.enableRepeatEvents(true);
    }

    static void round(int x, int y, int w, int h, int r, int c) {
        for (int i = 0; i < r; i++) {
            double d = r - i - .5;
            int in = r - (int) Math.round(Math.sqrt(r * r - d * d));
            drawRect(x + in, y + i, x + w - in, y + i + 1, c);
            drawRect(x + in, y + h - i - 1, x + w - in, y + h - i, c);
        }
        drawRect(x, y + r, x + w, y + h - r, c);
    }

    static void text(String s, float x, float y, float size, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(size, size, 1);
        TextFont.draw(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    static ItemStack icon(int id) {
        if (id == NAME) return new ItemStack(Items.name_tag);
        if (id == BLOCK) return new ItemStack(Blocks.stone);
        if (id == BRIGHT) return new ItemStack(Blocks.torch);
        if (id == PHYSICS) return new ItemStack(Items.apple);
        if (id == PING) return new ItemStack(Items.redstone);
        if (id == BIOME) return new ItemStack(Blocks.grass);
        if (id == POTIONS) return new ItemStack(Items.potionitem);
        if (id == CHEST) return new ItemStack(Items.diamond_chestplate);
        if (id == CAPE1) return new ItemStack(Items.blaze_powder);
        if (id == CAPE2) return new ItemStack(Items.nether_star);
        if (id == PURPLE_CAPE) return new ItemStack(Items.dye, 1, 5);
        if (id == WINGS) return new ItemStack(Items.feather);
        if (id == CUBE) return new ItemStack(Items.slime_ball);
        if (id == CHICK) return new ItemStack(Items.egg);
        if (id == HALO || id == CROWN) return new ItemStack(Items.golden_helmet);
        if (id == HORNS) return new ItemStack(Items.blaze_rod);
        if (id == BUNNY) return new ItemStack(Items.rabbit_foot);
        if (id == STARS) return new ItemStack(Items.glowstone_dust);
        if (id == CHINA) return new ItemStack(Items.wheat);
        if (id == CPS || id == KEYS) return new ItemStack(Blocks.stone_button);
        if (id == XYZ || id == COORD_CARD || id == DIRECTION) return new ItemStack(Items.compass);
        if (id == ARMOR || id == ARMOR_DURABILITY) return new ItemStack(Items.iron_chestplate);
        if (id == SPRINT || id == SPEED) return new ItemStack(Items.sugar);
        if (id == CROSS || id == HIT || id == COMBO || id == REACH) return new ItemStack(Items.iron_sword);
        if (id == TNT) return new ItemStack(Blocks.tnt);
        if (id == RAIN) return new ItemStack(Items.water_bucket);
        if (id == SNOW) return new ItemStack(Items.snowball);
        if (id == FIREBALL) return new ItemStack(Items.fire_charge);
        if (id == CLOCK) return new ItemStack(Items.clock);
        if (id == ZOOM) return new ItemStack(Items.ender_eye);
        return new ItemStack(Items.paper);
    }

    private int cols() { return tab == 1 ? 2 : 3; }

    private int cardW() { return tab == 1 ? 218 : 218; }

    // Entries are Integer ids from the client, or Bedwars mods
    private List<Object> shown() {
        List<Object> all = new ArrayList<Object>(), out = new ArrayList<Object>();
        if (tab > 1) return out;
        for (int id : tab == 1 ? COSMETIC_IDS : MOD_IDS) all.add(id);
        if (tab == 0) all.addAll(Arrays.asList(Bedwars.W.values()));
        for (Object o : all)
            if (name(o).toLowerCase().contains(query.toLowerCase())) out.add(o);
        return out;
    }

    private static String name(Object o) { return o instanceof Bedwars.W ? ((Bedwars.W) o).title : NAMES[(Integer) o]; }

    private void toggle(int x, int y, boolean value, int key) {
        slide[key] += ((value ? 1F : 0F) - slide[key]) * .3F;
        round(x, y, 34, 18, 9, value ? BLUE : 0xFF3A3F4B);
        round(x + 2 + Math.round(slide[key] * 16), y + 2, 14, 14, 7, 0xFFFFFFFF);
    }

    private void gear(int x, int y, int c) {
        String[] rows = {"...#.#...", ".#######.", ".##...##.", "##.....##", ".#.....#.", "##.....##", ".##...##.", ".#######.", "...#.#..."};
        for (int j = 0; j < 9; j++)
            for (int i = 0; i < 9; i++)
                if (rows[j].charAt(i) == '#') drawRect(x + i * 2, y + j * 2, x + i * 2 + 2, y + j * 2 + 2, c);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float pt) {
        int mx = (int) ((mouseX - ox) / k), my = (int) ((mouseY - oy) / k);
        drawRect(0, 0, width, height, 0x90000000);
        GlStateManager.pushMatrix();
        GlStateManager.translate(ox, oy, 0);
        GlStateManager.scale(k, k, 1);
        round(0, 0, W, H, 14, EDGE);
        round(1, 1, W - 2, H - 2, 13, 0xFF101116);
        text("AVEOR", 18, 14, 2.2F, 0xFFFFFF);
        for (int i = 0; i < 4; i++) {
            text(TABS[i], 130 + i * 95, 18, 1.4F, i == tab ? 0xFFFFFF : 0x8B909C);
            if (i == tab) drawRect(130 + i * 95, 36, 130 + i * 95 + (int) (TextFont.width(TABS[i]) * 1.4F), 38, BLUE);
        }
        round(520, 10, 164, 28, 8, CARD);
        text(query.isEmpty() ? "Search..." : query + "_", 532, 17, 1.4F, query.isEmpty() ? 0x6B707C : 0xFFFFFF);
        drawRect(1, 46, W - 1, 47, EDGE);

        List<Object> list = shown();
        scroll = Math.max(0, Math.min(scroll, (list.size() + cols() - 1) / cols() - 6));
        for (int n = scroll * cols(); n < list.size() && n < (scroll + 6) * cols(); n++) {
            Object o = list.get(n);
            Bedwars.W w = o instanceof Bedwars.W ? (Bedwars.W) o : null;
            int id = w == null ? (Integer) o : 100 + w.ordinal(), x = 14 + n % cols() * 226, y = 58 + (n / cols() - scroll) * 59;
            boolean hover = mx >= x && mx < x + cardW() && my >= y && my < y + 52;
            round(x, y, cardW(), 52, 9, hover ? 0xFF4A5263 : EDGE);
            round(x + 1, y + 1, cardW() - 2, 50, 8, hover ? 0xFF1F222A : CARD);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(w == null ? icon(id) : Bedwars.icon(w), x + 10, y + 18);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            text(name(o), x + 34, y + 20, Math.min(1.4F, 108F / TextFont.width(name(o))), 0xFFFFFF);
            toggle(x + 148, y + 17, w == null ? on[id] : w.on, id);
            gear(x + 190, y + 17, hover ? 0xFFFFFFFF : 0xFF8B909C);
        }
        if (tab == 1) {
            round(468, 58, 218, 348, 10, CARD);
            text("Live preview", 482, 68, 1.4F, 0xFFFFFF);
            text("Drag to rotate", 482, 88, 1.1F, 0x8B909C);
            round(482, 336, 190, 26, 7, EDGE);
            text("Move: " + Extras.GROUPS[group] + "  (click to change)", 490, 343, 1.1F, 0xFFFFFF);
            String[] arrows = {"Up", "Down", "Front", "Back", "Reset"};
            for (int i = 0; i < 5; i++) {
                round(482 + i * 38, 370, 36, 26, 7, i == 4 ? EDGE : BLUE);
                text(arrows[i], 486 + i * 38, 377, 1.1F, 0xFFFFFF);
            }
        }
        if (tab == 2) {
            text("Move your HUD with snap guides.", 40, 90, 1.6F, 0xC5C9D3);
            round(40, 130, 180, 40, 10, BLUE);
            text("Move HUD", 90, 142, 1.8F, 0xFFFFFF);
        }
        if (tab == 3) {
            text("FPS boost (fewer particles)", 40, 92, 1.6F, 0xFFFFFF);
            toggle(330, 90, fpsBoost, 200);
            round(40, 130, 180, 36, 9, EDGE);
            text("Reset HUD places", 62, 141, 1.5F, 0xFFFFFF);
        }
        GlStateManager.popMatrix();
        if (tab == 1) preview(ox + 577 * k, oy + 318 * k, 105 * k);
    }

    private void preview(float x, float y, float s) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;
        float body = p.renderYawOffset, prevBody = p.prevRenderYawOffset, yaw = p.rotationYaw, pitch = p.rotationPitch;
        float head = p.rotationYawHead, prevHead = p.prevRotationYawHead;
        GlStateManager.enableColorMaterial();
        GlStateManager.enableDepth();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 100F);
        GlStateManager.scale(-s, s, s);
        GlStateManager.rotate(180F, 0F, 0F, 1F);
        RenderHelper.enableStandardItemLighting();
        p.renderYawOffset = p.prevRenderYawOffset = p.rotationYaw = p.rotationYawHead = p.prevRotationYawHead = turn;
        p.rotationPitch = 0;
        RenderManager rm = mc.getRenderManager();
        rm.setPlayerViewY(180F);
        rm.setRenderShadow(false);
        rm.renderEntityWithPosYaw(p, 0, 0, 0, 0F, 1F);
        rm.setRenderShadow(true);
        p.renderYawOffset = body;
        p.prevRenderYawOffset = prevBody;
        p.rotationYaw = yaw;
        p.rotationPitch = pitch;
        p.rotationYawHead = head;
        p.prevRotationYawHead = prevHead;
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    private void options(int id) {
        try {
            Field outer = origin.getClass().getDeclaredField("this$0");
            outer.setAccessible(true);
            Constructor<?> c = Class.forName("com.aveor.AveorClient$Options").getDeclaredConstructors()[0];
            c.setAccessible(true);
            Object screen = c.getParameterTypes().length == 3
                    ? c.newInstance(outer.get(origin), id, tab == 1) : c.newInstance(id, tab == 1);
            mc.displayGuiScreen((GuiScreen) screen);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        int mx = (int) ((mouseX - ox) / k), my = (int) ((mouseY - oy) / k);
        if (my < 46) {
            for (int i = 0; i < 4; i++)
                if (mx >= 124 + i * 95 && mx < 214 + i * 95) { tab = i; scroll = 0; }
            return;
        }
        if (tab == 1 && mx >= 468) {
            if (my >= 336 && my < 362) group = (group + 1) % 4;
            else if (my >= 370 && my < 396 && mx >= 482) {
                int i = (mx - 482) / 38;
                if (i < 4) {
                    int axis = i / 2;
                    float next = Extras.move[group][axis] + (i % 2 == 0 ? -.05F : .05F);
                    Extras.move[group][axis] = Math.max(-.6F, Math.min(.6F, next));
                } else if (i == 4) Extras.move[group][0] = Extras.move[group][1] = 0;
            } else dragX = mouseX;
            return;
        }
        if (tab == 2 && mx >= 40 && mx < 220 && my >= 130 && my < 170) mc.displayGuiScreen(new Editor(this));
        if (tab == 3) {
            if (mx >= 330 && mx < 364 && my >= 90 && my < 108) fpsBoost = !fpsBoost;
            if (mx >= 40 && mx < 220 && my >= 130 && my < 166) Editor.tidy();
        }
        List<Object> list = shown();
        for (int n = scroll * cols(); n < list.size() && n < (scroll + 6) * cols(); n++) {
            Object o = list.get(n);
            int x = 14 + n % cols() * 226, y = 58 + (n / cols() - scroll) * 59;
            if (mx < x || mx >= x + cardW() || my < y || my >= y + 52) continue;
            boolean gear = mx >= x + 186 || button == 1;
            if (o instanceof Bedwars.W) {
                Bedwars.W w = (Bedwars.W) o;
                if (gear) w.color = (w.color + 1) % COLOR_NAMES.length;
                else w.on = !w.on;
                return;
            }
            int id = (Integer) o;
            if (gear) { options(id); return; }
            boolean now = !on[id];
            if (now && (id == CAPE1 || id == CAPE2 || id == PURPLE_CAPE)) on[CAPE1] = on[CAPE2] = on[PURPLE_CAPE] = false;
            on[id] = now;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragX < 0) return;
        turn += (mouseX - dragX) * 2;
        dragX = mouseX;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) { dragX = -1; }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll += wheel > 0 ? -1 : 1;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) { super.keyTyped(c, key); return; }
        if (key == Keyboard.KEY_BACK && !query.isEmpty()) query = query.substring(0, query.length() - 1);
        else if (c >= 32 && c < 127 && query.length() < 16) query += c;
        scroll = 0;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        AveorClient.save();
        Bedwars.save();
        Extras.saveMoves();
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }

    static class Editor extends GuiScreen {
        private static final int[] IDS = {FPS, CPS, XYZ, SPRINT, SNEAK, NAME, ARMOR, KEYS, PING, DIRECTION, SPEED,
                BIOME, CLOCK, POTIONS, REACH, COORD_CARD, ARMOR_DURABILITY, FIREBALL, COMBO};
        private final GuiScreen parent;
        // A widget is an Integer id from the client or a Bedwars mod
        private Object held;
        private int dx, dy, guideX = -1, guideY = -1;

        Editor(GuiScreen parent) { this.parent = parent; }

        private static List<Object> items() {
            List<Object> out = new ArrayList<Object>();
            for (int id : IDS) if (on[id]) out.add(id);
            for (Bedwars.W w : Bedwars.W.values()) if (w.on && Bedwars.movable(w)) out.add(w);
            return out;
        }

        static void tidy() {
            int x = 4, y = 4;
            for (int id : IDS) {
                if (!on[id]) continue;
                int h = boxH(id);
                if (y + h > 220) { y = 4; x += 130; }
                hudX[id] = x;
                hudY[id] = y;
                y += h + 4;
            }
            for (Bedwars.W w : Bedwars.W.values()) w.x = w.y = -1;
        }

        // Bedwars widgets that were never moved start in a column on the right
        @Override
        public void initGui() {
            int x = width - 110, y = 18;
            for (Bedwars.W w : Bedwars.W.values()) {
                if (!w.on || !Bedwars.movable(w) || w.x >= 0) continue;
                if (y > height - 70) { y = 18; x -= 114; }
                w.x = x;
                w.y = y;
                y += 14;
            }
        }

        private static int x(Object o) { return o instanceof Bedwars.W ? ((Bedwars.W) o).x : hudX[(Integer) o]; }

        private static int y(Object o) { return o instanceof Bedwars.W ? ((Bedwars.W) o).y : hudY[(Integer) o]; }

        private static void place(Object o, int x, int y) {
            if (o instanceof Bedwars.W) {
                ((Bedwars.W) o).x = x;
                ((Bedwars.W) o).y = y;
            } else {
                hudX[(Integer) o] = x;
                hudY[(Integer) o] = y;
            }
        }

        private static int boxH(Object o) {
            if (o instanceof Bedwars.W) return 10;
            int id = (Integer) o;
            return (int) ((id == KEYS ? 56 : id == ARMOR ? 40 : 10) * SIZES[size[id]]);
        }

        private int boxW(Object o) {
            if (o instanceof Bedwars.W) return Math.max(48, TextFont.width(((Bedwars.W) o).title));
            int id = (Integer) o;
            return (int) ((id == KEYS ? 72 : Math.max(48, fontRendererObj.getStringWidth(NAMES[id]))) * SIZES[size[id]]);
        }

        private boolean over(Object o, int mx, int my) {
            return mx >= x(o) - 3 && mx <= x(o) + boxW(o) + 3 && my >= y(o) - 3 && my <= y(o) + boxH(o) + 2;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0x60000000);
            for (int gx = 0; gx < width; gx += 24) drawRect(gx, 0, gx + 1, height, 0x14FFFFFF);
            for (int gy = 0; gy < height; gy += 24) drawRect(0, gy, width, gy + 1, 0x14FFFFFF);
            if (guideX >= 0) drawRect(guideX, 0, guideX + 1, height, BLUE);
            if (guideY >= 0) drawRect(0, guideY, width, guideY + 1, BLUE);
            for (Object o : items()) {
                int x = x(o), y = y(o);
                drawRect(x - 3, y - 3, x + boxW(o) + 3, y + boxH(o) + 2, o.equals(held) ? 0xC02B7FFF : 0xC0181A20);
                TextFont.draw(name(o), x, y, 0xFFFFFF);
            }
            String help = "Drag to move. Blue lines show alignment. ESC to go back.";
            TextFont.draw(help, (width - TextFont.width(help)) / 2, height - 14, 0xFFFFFF);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) {
            for (Object o : items())
                if (over(o, mx, my)) {
                    held = o;
                    dx = mx - x(o);
                    dy = my - y(o);
                }
        }

        @Override
        protected void mouseClickMove(int mx, int my, int button, long time) {
            if (held == null) return;
            int x = Math.round((mx - dx) / 4F) * 4, y = Math.round((my - dy) / 4F) * 4, w = boxW(held), h = boxH(held);
            guideX = guideY = -1;
            if (Math.abs(x + w / 2 - width / 2) < 6) { x = width / 2 - w / 2; guideX = width / 2; }
            if (Math.abs(y + h / 2 - height / 2) < 6) { y = height / 2 - h / 2; guideY = height / 2; }
            for (Object o : items()) {
                if (o.equals(held)) continue;
                if (Math.abs(x - x(o)) < 6) { x = x(o); guideX = x; }
                if (Math.abs(y - y(o)) < 6) { y = y(o); guideY = y; }
            }
            place(held, Math.max(0, Math.min(width - w, x)), Math.max(0, Math.min(height - h, y)));
        }

        @Override
        protected void mouseReleased(int mx, int my, int button) {
            held = null;
            guideX = guideY = -1;
        }

        @Override
        protected void keyTyped(char c, int key) {
            if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        }

        @Override
        public void onGuiClosed() {
            AveorClient.save();
            Bedwars.save();
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
