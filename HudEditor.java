package client.lite;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class HudEditor extends GuiScreen {
    private Hud.Widget dragging;
    private int offsetX, offsetY;

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        if (dragging != null) {
            dragging.x = Math.max(0, Math.min(width - dragging.width, mouseX - offsetX));
            dragging.y = Math.max(0, Math.min(height - dragging.height, mouseY - offsetY));
        }
        Hud.draw(true);
        drawCenteredString(fontRendererObj, "Drag: move. Right-click: turn off. Scroll: size. Middle-click: color.", width / 2, height / 2 - 66, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Hover + B: background, S: shadow, K: brackets, A: copy style to all", width / 2, height / 2 - 54, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        for (Hud.Widget w : Hud.Widget.values()) {
            if (!w.on || !over(w, mouseX, mouseY)) continue;
            if (button == 1) {
                w.on = !w.on;
                w.save();
            } else if (button == 2) {
                w.color = (w.color + 1) % Hud.COLOR_COUNT;
                w.save();
            } else if (button == 0) {
                dragging = w;
                offsetX = mouseX - w.x;
                offsetY = mouseY - w.y;
            }
            return;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (dragging != null) dragging.save();
        dragging = null;
    }

    private static boolean over(Hud.Widget w, int x, int y) {
        return x >= w.x && x <= w.x + w.width * w.scale && y >= w.y && y <= w.y + w.height * w.scale;
    }

    private Hud.Widget hovered() {
        int x = Mouse.getX() * width / mc.displayWidth;
        int y = height - Mouse.getY() * height / mc.displayHeight - 1;
        for (Hud.Widget w : Hud.Widget.values()) if (w.on && over(w, x, y)) return w;
        return null;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        Hud.Widget w = hovered();
        if (wheel == 0 || w == null) return;
        w.scale = Math.max(0.5F, Math.min(3F, w.scale + (wheel > 0 ? 0.1F : -0.1F)));
        w.save();
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        super.keyTyped(c, key);
        Hud.Widget w = hovered();
        if (w == null) return;
        if (key == Keyboard.KEY_B) w.background = !w.background;
        if (key == Keyboard.KEY_S) w.shadow = !w.shadow;
        if (key == Keyboard.KEY_K) w.brackets = !w.brackets;
        if (key == Keyboard.KEY_A) {
            for (Hud.Widget o : Hud.Widget.values()) {
                o.color = w.color;
                o.scale = w.scale;
                o.background = w.background;
                o.shadow = w.shadow;
                o.brackets = w.brackets;
                o.save();
            }
        }
        w.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
