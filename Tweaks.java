package client.lite;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class Tweaks {
    static final KeyBinding freelookKey = new KeyBinding("Freelook (hold)", org.lwjgl.input.Keyboard.KEY_V, "Aveor Client");
    static ScoreObjective hidden;
    private int hiddenTeamSlot = -1;
    private ScoreObjective main, team;

    private boolean looking;
    private int oldView, oldHurt;
    private float camYaw, camPitch, yaw, pitch, prevYaw, prevPitch;

    static ScoreObjective sidebar() {
        if (LiteClient.mc.theWorld == null) return null;
        Scoreboard board = LiteClient.mc.theWorld.getScoreboard();
        ScorePlayerTeam mine = board.getPlayersTeam(LiteClient.mc.thePlayer.getName());
        if (mine != null && mine.getChatFormat().getColorIndex() >= 0) {
            ScoreObjective o = board.getObjectiveInDisplaySlot(3 + mine.getChatFormat().getColorIndex());
            if (o != null) return o;
        }
        return board.getObjectiveInDisplaySlot(1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforeHud(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || e.isCanceled()) return;
        Scoreboard board = LiteClient.mc.theWorld.getScoreboard();
        hidden = sidebar();
        hiddenTeamSlot = -1;
        ScorePlayerTeam mine = board.getPlayersTeam(LiteClient.mc.thePlayer.getName());
        if (mine != null && mine.getChatFormat().getColorIndex() >= 0) {
            hiddenTeamSlot = 3 + mine.getChatFormat().getColorIndex();
            team = board.getObjectiveInDisplaySlot(hiddenTeamSlot);
            board.setObjectiveInDisplaySlot(hiddenTeamSlot, null);
        }
        main = board.getObjectiveInDisplaySlot(1);
        board.setObjectiveInDisplaySlot(1, null);
    }

    @SubscribeEvent
    public void afterHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Scoreboard board = LiteClient.mc.theWorld.getScoreboard();
        board.setObjectiveInDisplaySlot(1, main);
        if (hiddenTeamSlot >= 0) board.setObjectiveInDisplaySlot(hiddenTeamSlot, team);
        hidden = null;
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent e) {
        if (LiteClient.mc.thePlayer == null) return;
        if (e.phase == TickEvent.Phase.START) {
            oldHurt = LiteClient.mc.thePlayer.hurtTime;
            if (Extras.Toggle.NOHURT.on) LiteClient.mc.thePlayer.hurtTime = 0;

            boolean want = Extras.Toggle.FREELOOK.on && freelookKey.isKeyDown() && LiteClient.mc.currentScreen == null;
            if (want && !looking) {
                camYaw = LiteClient.mc.thePlayer.rotationYaw;
                camPitch = LiteClient.mc.thePlayer.rotationPitch;
                oldView = LiteClient.mc.gameSettings.thirdPersonView;
                LiteClient.mc.gameSettings.thirdPersonView = 1;
            } else if (!want && looking) {
                LiteClient.mc.gameSettings.thirdPersonView = oldView;
            }
            looking = want;
            if (looking) {
                yaw = LiteClient.mc.thePlayer.rotationYaw;
                pitch = LiteClient.mc.thePlayer.rotationPitch;
                prevYaw = LiteClient.mc.thePlayer.prevRotationYaw;
                prevPitch = LiteClient.mc.thePlayer.prevRotationPitch;
                setLook(camYaw, camPitch, camYaw, camPitch);
            }
        } else {
            LiteClient.mc.thePlayer.hurtTime = oldHurt;
            if (looking) {
                camYaw = LiteClient.mc.thePlayer.rotationYaw;
                camPitch = LiteClient.mc.thePlayer.rotationPitch;
                setLook(yaw, pitch, prevYaw, prevPitch);
            }
        }
    }

    private static void setLook(float y, float p, float py, float pp) {
        LiteClient.mc.thePlayer.rotationYaw = y;
        LiteClient.mc.thePlayer.rotationPitch = p;
        LiteClient.mc.thePlayer.prevRotationYaw = py;
        LiteClient.mc.thePlayer.prevRotationPitch = pp;
    }

    @SubscribeEvent
    public void onFire(RenderBlockOverlayEvent e) {
        if (!Extras.Toggle.LOWFIRE.on || e.overlayType != RenderBlockOverlayEvent.OverlayType.FIRE) return;
        e.setCanceled(true);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        GlStateManager.color(1F, 1F, 1F, 0.9F);
        GlStateManager.depthFunc(519);
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        TextureAtlasSprite s = LiteClient.mc.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
        LiteClient.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        for (int i = 0; i < 2; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(-(i * 2 - 1) * 0.24F, new float[] {-0.45F, -0.6F, -0.8F}[Setting.FIRE.get()], 0F);
            GlStateManager.rotate((i * 2 - 1) * 10F, 0F, 1F, 0F);
            wr.begin(7, DefaultVertexFormats.POSITION_TEX);
            wr.pos(-0.5, -0.5, -0.5).tex(s.getMaxU(), s.getMaxV()).endVertex();
            wr.pos(0.5, -0.5, -0.5).tex(s.getMinU(), s.getMaxV()).endVertex();
            wr.pos(0.5, 0.5, -0.5).tex(s.getMinU(), s.getMinV()).endVertex();
            wr.pos(-0.5, 0.5, -0.5).tex(s.getMaxU(), s.getMinV()).endVertex();
            tessellator.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.depthFunc(515);
    }
}
