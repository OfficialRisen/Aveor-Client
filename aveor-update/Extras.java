package com.aveor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.opengl.GL11;
import static com.aveor.AveorClient.*;

public class Extras {
    static void install() {
        Minecraft mc = Minecraft.getMinecraft();
        for (RenderPlayer r : mc.getRenderManager().getSkinMap().values()) r.addLayer(new Cosmetics());
        mc.getRenderManager().entityRenderMap.put(EntityItem.class, new Items(mc.getRenderManager()));
    }

    static void tint(int c, float shade) {
        GlStateManager.color((c >> 16 & 255) / 255F * shade, (c >> 8 & 255) / 255F * shade, (c & 255) / 255F * shade, 1F);
    }

    static void quad(int c, float shade, double... v) {
        tint(c, shade);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < v.length; i += 3) GL11.glVertex3d(v[i], v[i + 1], v[i + 2]);
        GL11.glEnd();
    }

    static void box(int c, double x, double y, double z, double X, double Y, double Z) {
        quad(c, 1F, x,y,z, X,y,z, X,Y,z, x,Y,z);
        quad(c, .9F, x,y,Z, X,y,Z, X,Y,Z, x,Y,Z);
        quad(c, .7F, x,y,z, x,y,Z, x,Y,Z, x,Y,z);
        quad(c, .7F, X,y,z, X,y,Z, X,Y,Z, X,Y,z);
        quad(c, 1F, x,y,z, X,y,z, X,y,Z, x,y,Z);
        quad(c, .5F, x,Y,z, X,Y,z, X,Y,Z, x,Y,Z);
    }

    static class Cosmetics implements LayerRenderer<EntityLivingBase> {
        @Override
        public void doRenderLayer(EntityLivingBase p, float swing, float amount, float t, float age,
                                  float yaw, float pitch, float scale) {
            if (p != Minecraft.getMinecraft().thePlayer || p.isInvisible()) return;
            GlStateManager.pushMatrix();
            if (p.isSneaking()) GlStateManager.translate(0F, 0.2F, 0F);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableCull();

            if (on[CHEST]) {
                int c = rgb(CHEST);
                box(c, -.27, -.01, -.15, .27, .68, .15);
                box(c, -.5, -.04, -.16, -.27, .22, .16);
                box(c, .27, -.04, -.16, .5, .22, .16);
                box(0xFFFFFF, -.14, .1, -.16, -.04, .2, -.15);
            }
            if (on[CAPE1] || on[CAPE2]) {
                int id = on[CAPE1] ? CAPE1 : CAPE2;
                float s = SIZES[size[id]];
                GlStateManager.pushMatrix();
                GlStateManager.translate(0F, 0F, .17F);
                GlStateManager.rotate(6F + Math.min(amount, 1F) * 60F, 1F, 0F, 0F);
                box(rgb(id), -.3 * s, 0, 0, .3 * s, .9 * s, .03);
                if (id == CAPE1) box(0xFFCC33, -.3 * s, .7 * s, .031, .3 * s, .8 * s, .04);
                else {
                    quad(0xFFFFFF, 1F, 0,.2*s,.04, .14*s,.4*s,.04, 0,.6*s,.04, -.14*s,.4*s,.04);
                }
                GlStateManager.popMatrix();
            }
            if (on[WINGS]) {
                float s = SIZES[size[WINGS]];
                for (int side = -1; side <= 1; side += 2) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(side * .06F, .15F, .2F);
                    GlStateManager.rotate(-side * (35F + (float) Math.sin(age * .15F) * 25F), 0F, 1F, 0F);
                    GlStateManager.scale(s, s, s);
                    for (int i = 0; i < 4; i++)
                        box(rgb(WINGS), side * i * .22, -.25 + i * .02, 0, side * (i + 1) * .22, .45 - i * .12, .03);
                    GlStateManager.popMatrix();
                }
            }
            if (Bedwars.W.HAT.on) {
                GlStateManager.pushMatrix();
                GlStateManager.rotate(yaw, 0F, 1F, 0F);
                GlStateManager.rotate(pitch, 1F, 0F, 0F);
                box(Bedwars.hatColor(), -.45, -.56, -.45, .45, -.52, .45);
                box(Bedwars.hatColor(), -.27, -.78, -.27, .27, -.56, .27);
                box(0x9B5CF6, -.28, -.62, -.28, .28, -.57, .28);
                GlStateManager.popMatrix();
            }
            if (on[CUBE]) pet(CUBE, .75F, age, false);
            if (on[CHICK]) pet(CHICK, -.75F, age, true);

            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
        }

        private void pet(int id, float x, float age, boolean chick) {
            float s = SIZES[size[id]];
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, -.15F + (float) Math.sin(age * .1F + x) * .08F, 0F);
            GlStateManager.scale(s, s, s);
            box(rgb(id), -.14, -.14, -.14, .14, .14, .14);
            box(0x111111, -.09, -.06, -.15, -.04, -.01, -.14);
            box(0x111111, .04, -.06, -.15, .09, -.01, -.14);
            if (chick) {
                box(0xFF9922, -.04, .01, -.21, .04, .06, -.14);
                box(rgb(id), -.21, -.03, -.06, -.14, .08, .1);
                box(rgb(id), .14, -.03, -.06, .21, .08, .1);
            } else {
                box(rgb(id), -.14, -.22, -.05, -.07, -.14, .05);
                box(rgb(id), .07, -.22, -.05, .14, -.14, .05);
            }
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
