package client.lite;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

public class ModOptions extends GuiScreen {
    private abstract static class Option {
        abstract String text();
        abstract void click();
    }

    private final GuiScreen parent;
    private final ModMenu.Tile tile;
    private final List<Option> options = new ArrayList<Option>();
    private KeyBinding listening;

    ModOptions(GuiScreen parent, ModMenu.Tile tile) {
        this.parent = parent;
        this.tile = tile;
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    private void setting(final Setting s) {
        options.add(new Option() {
            String text() { return s.text(); }
            void click() { s.next(); }
        });
    }

    private void toggle(final Extras.Toggle t) {
        options.add(new Option() {
            String text() { return t.title + ": " + onOff(t.on); }
            void click() { t.flip(); }
        });
    }

    private void widget(final Hud.Widget w) {
        options.add(new Option() {
            String text() { return "Size: " + Math.round(w.scale * 100) + "%"; }
            void click() {
                w.scale = w.scale >= 2F ? 0.5F : w.scale + 0.25F;
                w.save();
            }
        });
        options.add(new Option() {
            String text() { return "Text color: " + Setting.COLOR_NAMES[w.color % Hud.COLOR_COUNT]; }
            void click() {
                w.color = (w.color + 1) % Hud.COLOR_COUNT;
                w.save();
            }
        });
        options.add(new Option() {
            String text() { return "Background: " + onOff(w.background); }
            void click() {
                w.background = !w.background;
                w.save();
            }
        });
        options.add(new Option() {
            String text() { return "Text shadow: " + onOff(w.shadow); }
            void click() {
                w.shadow = !w.shadow;
                w.save();
            }
        });
        options.add(new Option() {
            String text() { return "Brackets: " + onOff(w.brackets); }
            void click() {
                w.brackets = !w.brackets;
                w.save();
            }
        });
    }

    private void key(final KeyBinding binding) {
        options.add(new Option() {
            String text() {
                return listening == binding ? "Press a key..." : "Key: " + Keyboard.getKeyName(binding.getKeyCode());
            }
            void click() { listening = binding; }
        });
    }

    private void size(final Hud.Widget w) {
        options.add(new Option() {
            String text() { return "Size: " + Math.round(w.scale * 100) + "%"; }
            void click() {
                w.scale = w.scale >= 2F ? 0.5F : w.scale + 0.25F;
                w.save();
            }
        });
    }

    private void settings(Setting... list) {
        for (Setting s : list) setting(s);
    }

    private String about() {
        if (tile.toggle != null) return tile.toggle.about;
        if (tile.widget != null) return "Shown on your screen. Use Move HUD to place it.";
        return tile.special == 1 ? "Stay sprinting without holding the key" : "See clearly in dark places";
    }

    @Override
    public void initGui() {
        options.clear();
        options.add(new Option() {
            String text() { return "Enabled: " + onOff(tile.on()); }
            void click() { tile.flip(); }
        });
        if (tile.widget == Hud.Widget.SCOREBOARD) {
            toggle(Extras.Toggle.SB_NUMBERS);
            toggle(Extras.Toggle.SB_BG);
            size(tile.widget);
        } else if (tile.widget != null) {
            widget(tile.widget);
            if (tile.widget == Hud.Widget.COORDS) setting(Setting.COORD_LAYOUT);
            if (tile.widget == Hud.Widget.CLOCK) setting(Setting.CLOCK_FORMAT);
            if (tile.widget == Hud.Widget.KEYSTROKES) setting(Setting.KEY_COLOR);
            if (tile.widget == Hud.Widget.ARMOR) setting(Setting.ARMOR_TEXT);
        } else if (tile.toggle != null) {
            switch (tile.toggle) {
                case CROSSHAIR: settings(Setting.SHAPE, Setting.SIZE, Setting.GAP, Setting.THICK,
                        Setting.CENTER_DOT, Setting.CROSS_COLOR); break;
                case OUTLINE: settings(Setting.OUTLINE_COLOR, Setting.OUTLINE_WIDTH, Setting.OUTLINE_FILL); break;
                case HITMARKER: settings(Setting.MARK_COLOR, Setting.MARK_SIZE, Setting.MARK_THICK,
                        Setting.MARK_STYLE, Setting.MARK_TIME, Setting.MARK_SOUND); break;
                case HITCOLOR: settings(Setting.HIT_COLOR); break;
                case PARTICLES: settings(Setting.PARTICLE); break;
                case LOW_HEALTH: settings(Setting.HEALTH_AT, Setting.HEALTH_COLOR); break;
                case DURABILITY: settings(Setting.DURA_AT); break;
                case CHAT: settings(Setting.CHAT_TIME, Setting.CHAT_STACK); break;
                case TNT: settings(Setting.TNT_COLOR, Setting.TNT_SIZE); break;
                case SNEAK: key(LiteClient.sneakKey); break;
                case DAY: settings(Setting.TIME); break;
                case WEATHER: settings(Setting.WEATHER); break;
                case LOWFIRE: settings(Setting.FIRE); break;
                case PHYSICS: settings(Setting.ITEM_SIZE); break;
                case FREELOOK: key(Tweaks.freelookKey); break;
                case CINEMATIC: key(LiteClient.zoomKey); settings(Setting.ZOOM, Setting.ZOOM_SMOOTH); break;
                case BLUR: settings(Setting.BLUR); break;
                case SMART_DC: settings(Setting.DC_TIME); break;
                case HAT: settings(Setting.HAT_COLOR); break;
                case HALO: settings(Setting.HALO_COLOR); break;
                case CAPE: settings(Setting.CAPE_A); break;
                case CAPE_STRIPE: settings(Setting.CAPE_B); break;
                case WINGS: settings(Setting.WING_COLOR); break;
                case SLIME: settings(Setting.SLIME_COLOR); break;
                case BEE: settings(Setting.BEE_COLOR); break;
                default: break;
            }
        } else if (tile.special == 1) key(LiteClient.sprintKey);
        else setting(Setting.BRIGHT);

        buttonList.clear();
        for (int i = 0; i < options.size(); i++)
            buttonList.add(new GuiButton(i, width / 2 - 152 + i % 2 * 154, 48 + i / 2 * 24, 150, 20, options.get(i).text()));
        buttonList.add(new GuiButton(100, width / 2 - 90, height - 26, 180, 20, "Back"));
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (listening == null) {
            super.keyTyped(c, code);
            return;
        }
        mc.gameSettings.setOptionKeyBinding(listening, code == Keyboard.KEY_ESCAPE ? Keyboard.KEY_NONE : code);
        KeyBinding.resetKeyBindingArrayAndHash();
        listening = null;
        initGui();
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 100) {
            mc.displayGuiScreen(parent);
            return;
        }
        options.get(b.id).click();
        initGui();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawRect(0, 0, width, height, 0xC014161F);
        drawCenteredString(fontRendererObj, tile.title, width / 2, 14, 0xFFFFFF);
        drawCenteredString(fontRendererObj, about(), width / 2, 28, 0x9AA0B4);
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
