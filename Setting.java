package client.lite;

/** A saved choice that moves to the next value when clicked. */
final class Setting {
    static final String[] COLOR_NAMES = {"White", "Red", "Green", "Blue", "Yellow", "Aqua", "Pink", "Orange",
            "Purple", "Black", "Rainbow"};
    private static final int[] COLORS = {0xFFFFFF, 0xFF4444, 0x44FF44, 0x4477FF, 0xFFFF44, 0x44FFFF, 0xFF55DD,
            0xFF9922, 0xAA44FF, 0x111111};

    final String key, label;
    private final String[] choices;
    private final int initial;

    private Setting(String key, String label, int initial, String... choices) {
        this.key = key;
        this.label = label;
        this.initial = initial;
        this.choices = choices;
    }

    private static Setting of(String key, String label, int initial, String... choices) {
        return new Setting(key, label, initial, choices);
    }

    private static Setting colorOf(String key, String label, int initial) {
        return new Setting(key, label, initial, COLOR_NAMES);
    }

    static int rgb(int index) {
        if (index >= 0 && index < COLORS.length) return COLORS[index];
        return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000F, 0.8F, 1F) & 0xFFFFFF;
    }

    static final Setting SHAPE = of("crosshair.shape", "Shape", 0, "Cross", "Dot", "Circle", "T shape", "Square");
    static final Setting SIZE = of("crosshair.size", "Size", 1, "2", "4", "6", "8", "10");
    static final Setting GAP = of("crosshair.gap", "Gap", 2, "0", "1", "2", "3", "5");
    static final Setting THICK = of("crosshair.thick", "Thickness", 0, "1", "2", "3");
    static final Setting CENTER_DOT = of("crosshair.dot", "Center dot", 0, "OFF", "ON");
    static final Setting CROSS_COLOR = colorOf("crosshair.color", "Color", 2);
    static final Setting OUTLINE_COLOR = colorOf("outline.color", "Line color", 5);
    static final Setting OUTLINE_WIDTH = of("outline.width", "Line width", 1, "1", "3", "5", "7");
    static final Setting OUTLINE_FILL = of("outline.fill", "Fill", 1, "OFF", "Light", "Strong");
    static final Setting MARK_COLOR = colorOf("mark.color", "Color", 0);
    static final Setting MARK_SIZE = of("mark.size", "Size", 1, "Small", "Medium", "Large");
    static final Setting MARK_THICK = of("mark.thick", "Thickness", 1, "1", "2", "3");
    static final Setting MARK_STYLE = of("mark.style", "Style", 0, "X shape", "Plus");
    static final Setting MARK_TIME = of("mark.time", "Stays for", 1, "0.2s", "0.4s", "0.8s");
    static final Setting MARK_SOUND = of("mark.sound", "Sound", 0, "OFF", "ON");
    static final Setting TNT_COLOR = colorOf("tnt.color", "Text color", 4);
    static final Setting TNT_SIZE = of("tnt.size", "Text size", 1, "Small", "Medium", "Large");
    static final Setting HIT_COLOR = colorOf("hit.color", "Color", 3);
    static final Setting BLUR = of("blur.amount", "Amount", 1, "Low", "Medium", "High");
    static final Setting ZOOM = of("zoom.amount", "Zoom", 1, "2x", "3x", "4x", "6x");
    static final Setting ZOOM_SMOOTH = of("zoom.smooth", "Smooth camera", 1, "OFF", "ON");
    static final Setting BRIGHT = of("bright.level", "Brightness", 2, "Low", "Medium", "Max");
    static final Setting HEALTH_AT = of("health.at", "Warn below", 1, "2 hearts", "3 hearts", "5 hearts");
    static final Setting HEALTH_COLOR = colorOf("health.color", "Color", 1);
    static final Setting CHAT_TIME = of("chat.time", "Timestamps", 1, "OFF", "ON");
    static final Setting CHAT_STACK = of("chat.stack", "Stack repeats", 1, "OFF", "ON");
    static final Setting TIME = of("time.value", "Time", 1, "Morning", "Noon", "Sunset", "Night");
    static final Setting WEATHER = of("weather.type", "Weather", 1, "Clear", "Rain", "Snow", "Thunder");
    static final Setting FIRE = of("fire.height", "Fire height", 1, "Medium", "Low", "Very low");
    static final Setting ITEM_SIZE = of("items.size", "Item size", 1, "Small", "Medium", "Large");
    static final Setting PARTICLE = of("particle.type", "Type", 0, "Magic", "Crit", "Both");
    static final Setting DURA_AT = of("dura.at", "Warn below", 0, "10%", "20%", "30%");
    static final Setting DC_TIME = of("dc.time", "Confirm time", 1, "2s", "3s", "5s");
    static final Setting HAT_COLOR = colorOf("hat.color", "Color", 1);
    static final Setting HALO_COLOR = colorOf("halo.color", "Color", 4);
    static final Setting CAPE_A = colorOf("cape.color", "Color", 1);
    static final Setting CAPE_B = colorOf("cape2.color", "Stripe color", 5);
    static final Setting WING_COLOR = colorOf("wing.color", "Color", 0);
    static final Setting SLIME_COLOR = colorOf("slime.color", "Color", 2);
    static final Setting BEE_COLOR = colorOf("bee.color", "Color", 4);
    static final Setting COORD_LAYOUT = of("coords.layout", "Layout", 0, "One line", "Three lines");
    static final Setting CLOCK_FORMAT = of("clock.format", "Format", 0, "24 hour", "12 hour");
    static final Setting KEY_COLOR = colorOf("keys.color", "Pressed color", 0);
    static final Setting ARMOR_TEXT = of("armor.text", "Durability", 1, "OFF", "ON");

    int get() {
        int i = LiteClient.cfg.get("options", key, initial).getInt();
        return i < 0 || i >= choices.length ? initial : i;
    }

    /** The chosen color, for color settings. */
    int color() {
        return rgb(get());
    }

    void next() {
        LiteClient.cfg.get("options", key, initial).set((get() + 1) % choices.length);
        LiteClient.cfg.save();
    }

    String text() {
        return label + ": " + choices[get()];
    }
}
