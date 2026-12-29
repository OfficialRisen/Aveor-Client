    private static void potions(Widget w, boolean editing) {
        int y = w.y, widest = 40;
        for (PotionEffect p : LiteClient.mc.thePlayer.getActivePotionEffects()) {
            String name = I18n.format(p.getEffectName());
            if (name.startsWith("potion.")) {
                name = name.substring(7);
                name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            }
            String s = name + " " + (p.getAmplifier() + 1) + "  " + Potion.getDurationString(p);
            string(w, s, w.x, y);
            widest = Math.max(widest, LiteClient.mc.fontRendererObj.getStringWidth(s));
            y += 10;
        }
        if (y == w.y && editing) LiteClient.mc.fontRendererObj.drawStringWithShadow("Potions", w.x, y, 0xAAAAAA);
        w.width = widest;
        w.height = Math.max(10, y - w.y);
    }
