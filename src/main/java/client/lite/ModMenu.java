package client.lite;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

public class ModMenu extends GuiScreen {
    private static final int W = 150, H = 24, TOP = 34;

    private static class Card {
        String header, title;
        Hud.Widget widget;
        Extras.Toggle toggle;
        int special, x, y;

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

    private final List<Card> cards = new ArrayList<Card>();
    private int scroll, contentHeight;

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(new GuiButton(1, width / 2 - 152, height - 26, 150, 20, "Move HUD"));
        buttonList.add(new GuiButton(2, width / 2 + 2, height - 26, 150, 20, "Turn all HUD off"));

        cards.clear();
        int y = 0;
        header("Mods", y);
        y += 14;
        int i = 0;
        add(i++, y, "Toggle sprint").special = 1;
        add(i++, y, "Fullbright").special = 2;
        for (Extras.Toggle t : Extras.Toggle.values()) add(i++, y, t.title).toggle = t;
        y += (i + 1) / 2 * (H + 4) + 8;

        header("HUD widgets", y);
        y += 14;
        i = 0;
        for (Hud.Widget w : Hud.Widget.values()) {
            String n = w.name();
            add(i++, y, n.charAt(0) + n.substring(1).toLowerCase(java.util.Locale.ROOT)).widget = w;
        }
        contentHeight = y + (i + 1) / 2 * (H + 4);
    }

    private void header(String text, int y) {
        Card c = new Card();
        c.header = text;
        c.x = width / 2 - 152;
        c.y = y;
        cards.add(c);
    }

    private Card add(int index, int y, String title) {
        Card c = new Card();
        c.title = title;
        c.x = width / 2 - 152 + index % 2 * (W + 4);
        c.y = y + index / 2 * (H + 4);
        cards.add(c);
        return c;
    }

    private boolean visible(Card c) {
        int y = TOP + c.y - scroll;
        return y >= TOP && y + (c.header == null ? H : 10) <= height - 32;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawRect(0, 0, width, height, 0xE0101018);
        drawCenteredString(fontRendererObj, "Aveor Client", width / 2, 12, 0xFFFFFF);
        for (Card c : cards) {
            if (!visible(c)) continue;
            int y = TOP + c.y - scroll;
            if (c.header != null) {
                fontRendererObj.drawString(c.header, c.x, y, 0xAAAAAA);
                continue;
            }
            boolean hover = mouseX >= c.x && mouseX < c.x + W && mouseY >= y && mouseY < y + H;
            drawRect(c.x, y, c.x + W, y + H, hover ? 0xFF2E3348 : 0xFF1E2130);
            fontRendererObj.drawString(fontRendererObj.trimStringToWidth(c.title, W - 40), c.x + 7, y + 8, 0xFFFFFF);
            boolean on = c.on();
            int sx = c.x + W - 30;
            drawRect(sx, y + 7, sx + 22, y + 17, on ? 0xFF3366FF : 0xFF555566);
            int knob = on ? sx + 13 : sx + 1;
            drawRect(knob, y + 8, knob + 8, y + 16, 0xFFFFFFFF);
        }
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) return;
        for (Card c : cards) {
            int y = TOP + c.y - scroll;
            if (c.header == null && visible(c) && mouseX >= c.x && mouseX < c.x + W && mouseY >= y && mouseY < y + H) {
                c.flip();
                return;
            }
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 1) mc.displayGuiScreen(new HudEditor());
        if (b.id == 2) {
            for (Hud.Widget w : Hud.Widget.values()) {
                w.on = false;
                w.save();
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int max = Math.max(0, contentHeight - (height - TOP - 32));
        scroll = Math.max(0, Math.min(max, scroll + (wheel > 0 ? -28 : 28)));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
