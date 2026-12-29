package client.lite;

import java.io.File;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityItem;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = "liteclient", name = "Aveor Client", version = "0.1", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class LiteClient {
    static final Minecraft mc = Minecraft.getMinecraft();
    static Configuration cfg;
    static boolean sprint, fullbright;
    static final KeyBinding sneakKey = new KeyBinding("Toggle sneak", Keyboard.KEY_H, "Aveor Client");
    static final ArrayDeque<Long> left = new ArrayDeque<Long>(), right = new ArrayDeque<Long>();

    private final KeyBinding menuKey = new KeyBinding("HUD editor", Keyboard.KEY_RSHIFT, "Aveor Client");
    static final KeyBinding zoomKey = new KeyBinding("Zoom", Keyboard.KEY_C, "Aveor Client");
    static final KeyBinding sprintKey = new KeyBinding("Toggle sprint", Keyboard.KEY_G, "Aveor Client");
    private final KeyBinding[] macroKeys = new KeyBinding[3];
    private final String[] macros = new String[3];
    private boolean zooming, oldSmooth;
    private float oldFov, zoomFov;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        cfg = new Configuration(new File(e.getModConfigurationDirectory(), "liteclient.cfg"));
        cfg.load();
        Hud.load();
        sprint = cfg.get("mods", "sprint", false).getBoolean();
        fullbright = cfg.get("mods", "fullbright", false).getBoolean();
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(zoomKey);
        ClientRegistry.registerKeyBinding(sprintKey);
        ClientRegistry.registerKeyBinding(sneakKey);
        Extras.load();
        for (int i = 0; i < 3; i++) {
            macroKeys[i] = new KeyBinding("Macro " + (i + 1), Keyboard.KEY_NONE, "Aveor Client");
            ClientRegistry.registerKeyBinding(macroKeys[i]);
            macros[i] = cfg.get("macros", "macro" + (i + 1), "").getString();
        }
        cfg.save();
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Extras());
        MinecraftForge.EVENT_BUS.register(new Tweaks());
        MinecraftForge.EVENT_BUS.register(new Effects());
        ClientRegistry.registerKeyBinding(Tweaks.freelookKey);
        RenderingRegistry.registerEntityRenderingHandler(EntityItem.class, new IRenderFactory<EntityItem>() {
            @Override
            public Render<? super EntityItem> createRenderFor(RenderManager manager) {
                return new FlatItems(manager);
            }
        });
    }

    static void save(String key, boolean value) {
        cfg.get("mods", key, false).set(value);
        cfg.save();
    }

    static void setFullbright(boolean on) {
        fullbright = on;
        mc.gameSettings.gammaSetting = on ? 100F : 1F;
        save("fullbright", on);
    }

    static void setSprint(boolean on) {
        sprint = on;
        if (!on) {
            int code = mc.gameSettings.keyBindSprint.getKeyCode();
            KeyBinding.setKeyBindState(code, code > 0 && Keyboard.isKeyDown(code));
        }
        save("sprint", on);
    }

    static int cps(ArrayDeque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) clicks.pollFirst();
        return clicks.size();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (menuKey.isPressed()) mc.displayGuiScreen(new ModMenu());
        if (sprintKey.isPressed()) setSprint(!sprint);
        if (sneakKey.isPressed()) Extras.Toggle.SNEAK.flip();
        for (int i = 0; i < 3; i++)
            if (macroKeys[i].isPressed() && !macros[i].isEmpty()) mc.thePlayer.sendChatMessage(macros[i]);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.buttonstate && e.button == 0) left.add(System.currentTimeMillis());
        if (e.buttonstate && e.button == 1) right.add(System.currentTimeMillis());
        if (zooming && e.dwheel != 0) {
            zoomFov = Math.max(5F, Math.min(60F, zoomFov + (e.dwheel > 0 ? -3F : 3F)));
            mc.gameSettings.fovSetting = zoomFov;
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        if (fullbright) mc.gameSettings.gammaSetting = new float[] {3F, 8F, 100F}[Setting.BRIGHT.get()];
        if (sprint && mc.currentScreen == null)
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);

        boolean want = Extras.Toggle.CINEMATIC.on && zoomKey.isKeyDown() && mc.currentScreen == null;
        if (want && !zooming) {
            oldFov = mc.gameSettings.fovSetting;
            oldSmooth = mc.gameSettings.smoothCamera;
            zoomFov = new float[] {45F, 30F, 22F, 15F}[Setting.ZOOM.get()];
            mc.gameSettings.fovSetting = zoomFov;
            mc.gameSettings.smoothCamera = Setting.ZOOM_SMOOTH.get() == 1;
        } else if (!want && zooming) {
            mc.gameSettings.fovSetting = oldFov;
            mc.gameSettings.smoothCamera = oldSmooth;
        }
        zooming = want;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Text e) {
        if (!mc.gameSettings.showDebugInfo && !(mc.currentScreen instanceof HudEditor) && !(mc.currentScreen instanceof ModMenu)) Hud.draw(false);
    }
}
