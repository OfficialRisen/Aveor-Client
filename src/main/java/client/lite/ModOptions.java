package client.lite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public class ModOptions extends GuiScreen {
    private abstract static class Option {
        abstract String text();
        abstract void click();
    }

    private final GuiScreen parent;
    private final ModMenu.Tile tile;
    private final List<Option> options = new ArrayList<Option>();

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
            String text() { return "Color: " + (w.color < Setting.COLOR_NAMES.length ? Setting.COLOR_NAMES[w.color] : "Rainbow"); }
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
            options.add(new Option() {
                String text() { return "Size: " + Math.round(tile.widget.scale * 100) + "%"; }
                void click() {
                    tile.widget.scale = tile.widget.scale >= 2F ? 0.5F : tile.widget.scale + 0.25F;
                    tile.widget.save();
                }
            });
        } else if (tile.widget != null) widget(tile.widget);
        else if (tile.toggle != null) {
            switch (tile.toggle) {
                case CROSSHAIR:
                    setting(Setting.SHAPE);
                    setting(Setting.SIZE);
                    setting(Setting.GAP);
                    setting(Setting.THICK);
                    setting(Setting.CROSS_COLOR);
                    break;
                case HITCOLOR: setting(Setting.HIT_COLOR); break;
                case BLUR: setting(Setting.BLUR); break;
                case CINEMATIC: setting(Setting.ZOOM); break;
                case HAT: setting(Setting.HAT_COLOR); break;
                case HALO: setting(Setting.HALO_COLOR); break;
                default: break;
            }
        }
        buttonList.clear();
        for (int i = 0; i < options.size(); i++)
            buttonList.add(new GuiButton(i, width / 2 - 90, 36 + i * 22, 180, 20, options.get(i).text()));
        buttonList.add(new GuiButton(100, width / 2 - 90, height - 26, 180, 20, "Back"));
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
        drawCenteredString(fontRendererObj, tile.title, width / 2, 16, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
