package com.aveor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import static com.aveor.AveorClient.*;

public class Extras {
    // Where each cosmetic group sits: {up/down, front/back}
    static final String[] GROUPS = {"Hats", "Cape", "Wings", "Pets"};
    static final float[][] move = new float[4][2];

    static java.io.File moveFile() {
        return new java.io.File(Minecraft.getMinecraft().mcDataDir, "config/aveor-cosmetics.properties");
    }

    static void saveMoves() {
        java.util.Properties p = new java.util.Properties();
        for (int i = 0; i < 4; i++) p.setProperty(GROUPS[i], move[i][0] + "," + move[i][1]);
        try (java.io.OutputStream out = new java.io.FileOutputStream(moveFile())) { p.store(out, "Aveor"); }
        catch (java.io.IOException e) { e.printStackTrace(); }
    }

    private static void loadMoves() {
        java.util.Properties p = new java.util.Properties();
        try (java.io.InputStream in = new java.io.FileInputStream(moveFile())) { p.load(in); }
        catch (java.io.IOException ignored) { }
        for (int i = 0; i < 4; i++) {
            String[] v = p.getProperty(GROUPS[i], "0,0").split(",");
            move[i][0] = Float.parseFloat(v[0]);
            move[i][1] = Float.parseFloat(v[1]);
        }
    }

    static void shift(int group) { GlStateManager.translate(0F, move[group][0], move[group][1]); }

    static void install() {
        loadMoves();
        Minecraft mc = Minecraft.getMinecraft();
        for (RenderPlayer r : mc.getRenderManager().getSkinMap().values()) r.addLayer(new Cosmetics(r));
        mc.getRenderManager().entityRenderMap.put(EntityItem.class, new Items(mc.getRenderManager()));
        MinecraftForge.EVENT_BUS.register(new LabyScreen.Swap());
        Bedwars.load();
        MinecraftForge.EVENT_BUS.register(new Bedwars());
    }

    static void tint(int c, float shade, float a) {
        GlStateManager.color((c >> 16 & 255) / 255F * shade, (c >> 8 & 255) / 255F * shade, (c & 255) / 255F * shade, a);
    }

    static void shape(int mode, int c, float shade, float a, double... v) {
        tint(c, shade, a);
        GL11.glBegin(mode);
        for (int i = 0; i < v.length; i += 3) GL11.glVertex3d(v[i], v[i + 1], v[i + 2]);
        GL11.glEnd();
    }

    static void quad(int c, float shade, double... v) { shape(GL11.GL_QUADS, c, shade, 1F, v); }

    static void box(int c, double x, double y, double z, double X, double Y, double Z) {
        quad(c, .9F, x,y,z, X,y,z, X,Y,z, x,Y,z);
        quad(c, .85F, x,y,Z, X,y,Z, X,Y,Z, x,Y,Z);
        quad(c, .65F, x,y,z, x,y,Z, x,Y,Z, x,Y,z);
        quad(c, .65F, X,y,z, X,y,Z, X,Y,Z, X,Y,z);
        quad(c, 1F, x,y,z, X,y,z, X,y,Z, x,y,Z);
        quad(c, .5F, x,Y,z, X,Y,z, X,Y,Z, x,Y,Z);
    }

    // Ring lying flat: radius r, tube thickness t
    static void torus(int c, float a, double r, double t) {
        for (int i = 0; i < 32; i++) {
            GL11.glBegin(GL11.GL_QUAD_STRIP);
            for (int j = 0; j <= 10; j++) {
                double v = j * Math.PI / 5;
                tint(c, .75F + .25F * (float) Math.cos(v), a);
                for (int s = 0; s < 2; s++) {
                    double u = (i + s) * Math.PI / 16, d = r + t * Math.cos(v);
                    GL11.glVertex3d(d * Math.cos(u), t * Math.sin(v), d * Math.sin(u));
                }
            }
            GL11.glEnd();
        }
    }

    static void star(int c, double r) {
        double[] x = new double[11], y = new double[11];
        for (int i = 0; i < 11; i++) {
            double a = i * Math.PI / 5 - Math.PI / 2, d = i % 2 == 0 ? r : r * .45;
            x[i] = Math.cos(a) * d;
            y[i] = Math.sin(a) * d;
        }
        for (int i = 0; i < 10; i++) {
            shape(GL11.GL_TRIANGLES, c, 1F, 1F, 0,0,.03, x[i],y[i],0, x[i+1],y[i+1],0);
            shape(GL11.GL_TRIANGLES, c, .75F, 1F, 0,0,-.03, x[i],y[i],0, x[i+1],y[i+1],0);
        }
    }

    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int sh = 0; sh <= 16; sh += 8)
            out |= (int) ((a >> sh & 255) * (1 - t) + (b >> sh & 255) * t) << sh;
        return out;
    }

    // Small glowing four-point sparkle
    static void sparkle(int c, double x, double y, double z, double r) {
        shape(GL11.GL_QUADS, c, 1F, .9F, x, y - r, z, x + r * .22, y, z, x, y + r, z, x - r * .22, y, z);
        shape(GL11.GL_QUADS, c, 1F, .9F, x - r, y, z, x, y - r * .22, z, x + r, y, z, x, y + r * .22, z);
    }

    static class Cosmetics implements LayerRenderer<EntityLivingBase> {
        private static final ResourceLocation DIAMOND = new ResourceLocation("textures/models/armor/diamond_layer_1.png");
        private final RenderPlayer renderer;
        private final ModelBiped armor = new ModelBiped(1.0F);

        Cosmetics(RenderPlayer renderer) { this.renderer = renderer; }

        @Override
        public void doRenderLayer(EntityLivingBase e, float swing, float amount, float pt, float age,
                                  float yaw, float pitch, float scale) {
            if (e != Minecraft.getMinecraft().thePlayer || e.isInvisible()) return;
            AbstractClientPlayer p = (AbstractClientPlayer) e;
            ModelPlayer m = renderer.getMainModel();
            GlStateManager.pushMatrix();
            if (p.isSneaking()) GlStateManager.translate(0F, 0.2F, 0F);
            if (on[CHEST] && p.getCurrentArmor(2) == null) chest(m, scale);

            float lastX = OpenGlHelper.lastBrightnessX, lastY = OpenGlHelper.lastBrightnessY;
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glShadeModel(GL11.GL_SMOOTH);

            head(m, age);
            back(m, p, pt, age);
            float time = (System.currentTimeMillis() % 1000000L) / 1000F;
            if (on[CUBE]) pet(CUBE, .75F, time, false);
            if (on[CHICK]) pet(CHICK, -.75F, time, true);
            if (on[STARS]) {
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
                for (int i = 0; i < 4; i++) {
                    double a = time * 1.8 + i * Math.PI / 2;
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(Math.cos(a) * .65, .5 + Math.sin(time * 3 + i * 1.5) * .15, Math.sin(a) * .65);
                    GlStateManager.rotate(time * 120F + i * 90, 0F, 1F, 0F);
                    star(rgb(STARS), .1 * SIZES[size[STARS]]);
                    GlStateManager.popMatrix();
                    for (int t = 1; t <= 6; t++) {
                        double b = a - t * .13;
                        sparkle(mix(rgb(STARS), 0xFFFFFF, .4), Math.cos(b) * .65,
                                .5 + Math.sin((time - t * .07) * 3 + i * 1.5) * .15, Math.sin(b) * .65, .045 - t * .006);
                    }
                }
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
            }

            GL11.glShadeModel(GL11.GL_FLAT);
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        // Real diamond armor texture on a slightly larger biped that copies the player's pose
        private void chest(ModelPlayer m, float scale) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(DIAMOND);
            ModelBase.copyModelAngles(m.bipedBody, armor.bipedBody);
            ModelBase.copyModelAngles(m.bipedRightArm, armor.bipedRightArm);
            ModelBase.copyModelAngles(m.bipedLeftArm, armor.bipedLeftArm);
            GlStateManager.color(1F, 1F, 1F, 1F);
            armor.bipedBody.render(scale);
            armor.bipedRightArm.render(scale);
            armor.bipedLeftArm.render(scale);
        }

        private void head(ModelPlayer m, float age) {
            GlStateManager.pushMatrix();
            m.bipedHead.postRender(0.0625F);
            shift(0);
            if (on[CHINA]) {
                int c = rgb(CHINA);
                for (int i = 0; i < 32; i++) {
                    double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                    shape(GL11.GL_TRIANGLES, c, i % 2 == 0 ? 1F : .85F, .9F, 0, -.82, 0,
                            Math.cos(a) * .52, -.52, Math.sin(a) * .52, Math.cos(b) * .52, -.52, Math.sin(b) * .52);
                }
            }
            if (on[CHINA]) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0F, -.525F, 0F);
                torus(mix(rgb(CHINA), 0, .4), 1F, .52, .016);
                GlStateManager.translate(0F, -.3F, 0F);
                torus(0xFFFFFF, 1F, .02, .022);
                GlStateManager.popMatrix();
                double sway = Math.sin(age * .12) * .04;
                box(0xE0304A, .49 + sway, -.52, -.012, .515 + sway, -.34, .012);
                box(0xFFCC33, .475 + sway, -.36, -.028, .53 + sway, -.32, .028);
            }
            if (on[CROWN]) {
                int c = rgb(CROWN);
                for (int side = 0; side < 4; side++) {
                    GlStateManager.pushMatrix();
                    GlStateManager.rotate(side * 90F, 0F, 1F, 0F);
                    box(c, -.29, -.6, -.29, .29, -.52, -.26);
                    for (int i = -1; i <= 1; i++)
                        shape(GL11.GL_TRIANGLES, c, 1F, 1F, i * .19 - .09, -.6, -.28, i * .19 + .09, -.6, -.28, i * .19, -.74, -.28);
                    box(mix(0xE0304A, 0xFF9AB0, .5 + .5 * Math.sin(age * .2 + side)), -.035, -.595, -.3, .035, -.53, -.29);
                    box(0x3FA9F5, -.19, -.58, -.295, -.15, -.54, -.29);
                    box(0x3FD67A, .15, -.58, -.295, .19, -.54, -.29);
                    box(mix(c, 0, .3), -.29, -.535, -.295, .29, -.515, -.29);
                    for (int i = -1; i <= 1; i++) sparkle(0xFFFFFF, i * .19, -.75, -.285,
                            .045 * Math.max(0, Math.sin(age * .15 + side * 1.7 + i)));
                    GlStateManager.popMatrix();
                }
            }
            if (on[HALO]) {
                float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
                GlStateManager.pushMatrix();
                GlStateManager.translate(0F, -.74F + (float) Math.sin(age * .1F) * .04F, 0F);
                torus(rgb(HALO), 1F, .22, .032);
                torus(0xFFFFFF, .7F, .22, .012);
                for (int i = 0; i < 5; i++) {
                    double a = age * .09 + i * Math.PI * 2 / 5;
                    sparkle(0xFFFFFF, Math.cos(a) * .22, Math.sin(age * .2 + i) * .05, Math.sin(a) * .22,
                            .02 + .035 * Math.abs(Math.sin(age * .12 + i)));
                }
                GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
                GlStateManager.depthMask(false);
                torus(rgb(HALO), .18F, .22, .075);
                GlStateManager.depthMask(true);
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                GlStateManager.popMatrix();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
            }
            for (int s = -1; s <= 1; s += 2) {
                if (on[HORNS]) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(s * .2F, -.46F, -.08F);
                    GlStateManager.rotate(s * 55F, 0F, 0F, 1F);
                    for (int i = 0; i < 6; i++) {
                        double w = .06 - i * .008;
                        box(i > 3 ? 0x2A1014 : rgb(HORNS), -w, -.075, -w, w, .012, w);
                        if (i == 1 || i == 3) box(0x3A1018, -w - .006, -.03, -w - .006, w + .006, -.012, w + .006);
                        if (i == 5) sparkle(0xFF6A3C, 0, -.085, 0, .045 + .02 * Math.sin(age * .25 + s));
                        GlStateManager.translate(0F, -.07F, 0F);
                        GlStateManager.rotate(-s * 14F, 0F, 0F, 1F);
                    }
                    GlStateManager.popMatrix();
                }
                if (on[BUNNY]) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(s * .13F, -.5F, 0F);
                    GlStateManager.rotate(s * 10F + (float) Math.sin(age * .08F) * 3F, 0F, 0F, 1F);
                    box(rgb(BUNNY), -.06, -.42, -.035, .06, 0, .035);
                    box(0xF4A6C0, -.03, -.37, -.04, .03, -.05, -.036);
                    GlStateManager.popMatrix();
                }
            }
            GlStateManager.popMatrix();
        }

        private void back(ModelPlayer m, AbstractClientPlayer p, float pt, float age) {
            int cape = on[CAPE1] ? CAPE1 : on[CAPE2] ? CAPE2 : on[PURPLE_CAPE] ? PURPLE_CAPE : -1;
            if (cape >= 0) cape(cape, p, pt, age);
            if (!on[WINGS]) return;
            GlStateManager.pushMatrix();
            m.bipedBody.postRender(0.0625F);
            shift(2);
            float s = SIZES[size[WINGS]], beat = (float) Math.sin(age * (p.onGround ? .12F : .5F));
            int c = rgb(WINGS), tip = mix(c, 0xFFFFFF, .65);
            for (int side = -1; side <= 1; side += 2) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(side * .07F, .18F, .19F);
                GlStateManager.scale(s, s, s);
                GlStateManager.rotate(-side * (30F + beat * 22F), 0F, 1F, 0F);
                for (int joint = 0; joint < 3; joint++) {
                    double len = .3 - joint * .02;
                    box(mix(c, 0, .35), Math.min(0, side * len), -.035, -.015, Math.max(0, side * len), .025, .045);
                    // Long flight feathers, then a shorter brighter row on top
                    for (int layer = 0; layer < 2; layer++)
                        for (int i = 0; i < 4; i++) {
                            double x = side * i * len / 4, w = side * len / 3.4;
                            double drop = ((layer == 0 ? .34 : .17) + joint * .07 + i * .02) * (joint == 2 ? 1 - i * .12 : 1);
                            double z = .012 + layer * .014 + i * .002;
                            double sway = Math.sin(age * .2 + i * .6 + joint) * .012;
                            quad(layer == 0 ? mix(c, tip, joint * .35) : mix(c, 0xFFFFFF, .2), 1F - i * .05F,
                                    x, 0, z, x + w, 0, z, x + w + side * .035, drop * .8 + sway, z, x + side * .03, drop + sway, z);
                        }
                    GlStateManager.translate(side * (float) len, -.02F, 0F);
                    GlStateManager.rotate(-side * ((float) Math.sin(age * (p.onGround ? .12F : .5F) - (joint + 1) * .9F) * 18F), 0F, 1F, 0F);
                    GlStateManager.rotate(side * (joint == 0 ? -16F : 14F), 0F, 0F, 1F);
                }
                sparkle(0xFFFFFF, 0, .05 + Math.sin(age * .15 + side) * .1, .05, .03 + .02 * Math.sin(age * .4));
                GlStateManager.popMatrix();
            }
            GlStateManager.popMatrix();
        }

        // Same motion as the vanilla cape, plus a ripple and an animated pattern
        private void cape(int id, AbstractClientPlayer p, float pt, float age) {
            double dx = p.prevChasingPosX + (p.chasingPosX - p.prevChasingPosX) * pt - (p.prevPosX + (p.posX - p.prevPosX) * pt);
            double dy = p.prevChasingPosY + (p.chasingPosY - p.prevChasingPosY) * pt - (p.prevPosY + (p.posY - p.prevPosY) * pt);
            double dz = p.prevChasingPosZ + (p.chasingPosZ - p.prevChasingPosZ) * pt - (p.prevPosZ + (p.posZ - p.prevPosZ) * pt);
            double body = (p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt) * Math.PI / 180;
            double sin = Math.sin(body), cos = -Math.cos(body);
            float lift = (float) Math.max(-6, Math.min(32, dy * 10));
            float fwd = (float) Math.max(0, (dx * sin + dz * cos) * 100);
            float side = (float) ((dx * cos - dz * sin) * 100);
            float walk = p.prevDistanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * pt;
            lift += (float) Math.sin(walk * 6F) * 32F * (p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * pt);
            if (p.isSneaking()) lift += 25F;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, 0F, on[CHEST] ? .2F : .14F);
            shift(1);
            GlStateManager.rotate(Math.min(110F, 6F + fwd / 2F + lift), 1F, 0F, 0F);
            GlStateManager.rotate(side / 2F, 0F, 0F, 1F);
            GlStateManager.rotate(-side / 2F, 0F, 1F, 0F);
            float s = SIZES[size[id]];
            double wave = .006 + Math.min(fwd, 40) * .0004;
            for (int row = 0; row < 32; row++)
                for (int col = 0; col < 20; col++) {
                    double x = (-.3125 + col * .03125) * s, y = row * .03125 * s, w = .03125 * s;
                    double z = Math.sin(age * .25 - row * .25) * wave * row / 2, Z = Math.sin(age * .25 - (row + 1) * .25) * wave * (row + 1) / 2;
                    quad(pattern(id, col, row, age), .93F + .07F * (float) Math.cos(age * .25 - row * .25),
                            x,y,z, x+w,y,z, x+w,y+w,Z, x,y+w,Z);
                }
            GlStateManager.popMatrix();
        }

        private int pattern(int id, int col, int row, float age) {
            boolean edge = col == 0 || col == 19 || row == 31 || row == 0;
            double dx = Math.abs(col - 9.5), dy = Math.abs(row - 13);
            if (id == CAPE1) {
                if (edge) return mix(0xC87A12, 0xFFE9A0, .5 + .5 * Math.sin((col + row) * .5 - age * .3));
                // A flickering flame emblem over rising fire
                if (dx < (row - 5) * .45 + Math.sin(row * .8 - age * .5) && row < 20)
                    return mix(0xFFF3B0, 0xFF5A12, dx / 6 + (20 - row) / 30.0);
                double heat = row / 31.0 + Math.sin(col * .9 + age * .3) * .14 + Math.sin(col * .45 - age * .2 + row * .4) * .12;
                return heat < .55 ? mix(0x1A0505, 0x7A1208, heat / .55) : mix(0x7A1208, 0xFFA21F, (heat - .55) / .45);
            }
            if (id == CAPE2) {
                if (edge) return mix(0x4A5BD0, 0xC8D2FF, .5 + .5 * Math.sin((col - row) * .4 + age * .25));
                if (dx + dy < 7 && (dx < 1 || dy < 1 || dx + dy < 4)) return mix(0xFFFFFF, 0x8FA8FF, (dx + dy) / 7);
                int hash = (col * 73 + row * 151) % 47;
                if (hash < 3) return mix(0x1D2450, 0xFFFFFF, .5 + .5 * Math.sin(age * .2 + col * 3 + row));
                double nebula = Math.sin(col * .3 + age * .04) + Math.sin(row * .22 - age * .05);
                return mix(0x0E1230, 0x3B2170, (nebula + 2) / 4);
            }
            int c = rgb(id);
            if (edge || (int) (dx + dy) == 7) return mix(c, 0xFFFFFF, .6);
            double sheen = Math.pow(Math.max(0, Math.sin((row + col * .7) * .18 - age * .09)), 8);
            return mix(mix(c, 0, .35 + row / 90.0), 0xFFFFFF, sheen * .7);
        }

        private void pet(int id, float x, float time, boolean chick) {
            float s = SIZES[size[id]];
            GlStateManager.pushMatrix();
            shift(3);
            GlStateManager.translate(x, -.2F + (float) Math.sin(time * 2 + x) * .08F, 0F);
            GlStateManager.scale(s, s, s);
            box(rgb(id), -.13, -.13, -.13, .13, .13, .13);
            boolean blink = (time + x * 3) % 3.5F < .15F;
            for (int side = -1; side <= 1; side += 2) {
                box(0x111111, side * .065 - .022, blink ? -.02 : -.06, -.14, side * .065 + .022, blink ? -.005 : .005, -.13);
                if (!blink) box(0xFFFFFF, side * .065 - .012, -.052, -.145, side * .065 + .004, -.035, -.14);
                box(0xF48FA8, side * .1 - .02, .02, -.135, side * .1 + .02, .045, -.13);
            }
            if (chick) {
                double flap = Math.sin(time * 10) * .05;
                box(0xFF9922, -.04, .02, -.2, .04, .055, -.13);
                box(0xE07A10, -.03, .055, -.18, .03, .075, -.13);
                box(0xE0304A, -.02, -.19, -.05, .02, -.13, .05);
                for (int side = -1; side <= 1; side += 2) {
                    box(mix(rgb(id), 0xFFFFFF, .3), Math.min(side * .13, side * .22), -.02 - flap, -.05,
                            Math.max(side * .13, side * .22), .06 - flap, .09);
                    box(0xFF9922, side * .06 - .02, .13, -.06, side * .06 + .02, .19, .0);
                }
            } else {
                int dark = mix(rgb(id), 0, .3);
                double wag = Math.sin(time * 7) * .05;
                box(dark, -.12, -.2, -.04, -.06, -.13, .04);
                box(dark, .06, -.2, -.04, .12, -.13, .04);
                box(dark, -.02 + wag, .03, .13, .02 + wag, .07, .24);
                box(mix(rgb(id), 0xFFFFFF, .4), -.09, .06, -.135, .09, .13, -.13);
            }
            sparkle(0xFFFFFF, Math.cos(time * 2) * .22, Math.sin(time * 2) * .08, Math.sin(time * 2) * .22, .035);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() { return false; }
    }

    static class Items extends RenderEntityItem {
        Items(RenderManager m) { super(m, Minecraft.getMinecraft().getRenderItem()); }

        @Override
        public void doRender(EntityItem e, double x, double y, double z, float yaw, float t) {
            ItemStack stack = e.getEntityItem();
            if (!on[PHYSICS] || stack == null) { super.doRender(e, x, y, z, yaw, t); return; }
            Minecraft mc = Minecraft.getMinecraft();
            IBakedModel model = mc.getRenderItem().getItemModelMesher().getItemModel(stack);
            boolean solid = model.isGui3d();
            float s = SIZES[size[PHYSICS]];
            mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            GlStateManager.pushMatrix();
            GlStateManager.enableRescaleNormal();
            GlStateManager.translate(x, y + (solid ? .08 : .02), z);
            GlStateManager.rotate(e.hoverStart * 57.3F, 0F, 1F, 0F);
            if (!e.onGround) GlStateManager.rotate((e.getAge() + t) * 25F, 1F, 0F, 0F);
            else if (!solid) GlStateManager.rotate(90F, 1F, 0F, 0F);
            GlStateManager.scale(s, s, s);
            model = ForgeHooksClient.handleCameraTransforms(model, ItemCameraTransforms.TransformType.GROUND);
            mc.getRenderItem().renderItem(stack, model);
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityItem e) { return TextureMap.locationBlocksTexture; }
    }
}
