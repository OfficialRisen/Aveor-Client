package com.aveor;

import java.awt.*;
import java.awt.image.BufferedImage;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.StringUtils;
import org.lwjgl.opengl.GL11;

// Smooth font drawn once into a texture, 9 units tall like the vanilla font
final class TextFont {
    private static final int CELL = 40;
    private static final float K = 9F / 34F;
    private static final int[] WIDTH = new int[256];
    private static DynamicTexture texture;

    private static void build() {
        if (texture != null) return;
        BufferedImage img = new BufferedImage(640, 640, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("Segoe UI", Font.BOLD, 30));
        g.setColor(Color.WHITE);
        for (int c = 32; c < 256; c++) {
            WIDTH[c] = Math.min(CELL - 1, g.getFontMetrics().charWidth((char) c));
            g.drawString(String.valueOf((char) c), c % 16 * CELL, c / 16 * CELL + 29);
        }
        g.dispose();
        texture = new DynamicTexture(img);
    }

    private static char safe(char c) { return c >= 32 && c < 256 ? c : '?'; }

    static int width(String s) {
        build();
        int w = 0;
        for (char c : StringUtils.stripControlCodes(s).toCharArray()) w += WIDTH[safe(c)];
        return (int) Math.ceil(w * K);
    }

    static void draw(String s, float x, float y, int rgb) {
        build();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(texture.getGlTextureId());
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(K, K, 1);
        GlStateManager.color((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1F);
        int at = 0;
        for (char ch : StringUtils.stripControlCodes(s).toCharArray()) {
            char c = safe(ch);
            Gui.drawScaledCustomSizeModalRect(at, 0, c % 16 * CELL, c / 16 * CELL, WIDTH[c], CELL, WIDTH[c], CELL, 640, 640);
            at += WIDTH[c];
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
    }
}
