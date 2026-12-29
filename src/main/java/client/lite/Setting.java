package client.lite;

/** A saved choice that moves to the next value when clicked. */
final class Setting {
    static final String[] COLOR_NAMES = {"White", "Red", "Green", "Blue", "Yellow", "Aqua", "Pink"};
    static final int[] COLORS = {0xFFFFFF, 0xFF4444, 0x44FF44, 0x4477FF, 0xFFFF44, 0x44FFFF, 0xFF55DD};

    final String key, label;
    final String[] choices;
    private final int initial;

    private Setting(String key, String label, int initial, String... choices) {
        this.key = key;
        this.label = label;
        this.initial = initial;
        this.choices = choices;
    }

    static final Setting SHAPE = new Setting("crosshair.shape", "Shape", 0, "Cross", "Dot", "Circle", "T shape", "Square");
    static final Setting SIZE = new Setting("crosshair.size", "Size", 1, "2", "4", "6", "8", "10");
    static final Setting GAP = new Setting("crosshair.gap", "Gap", 2, "0", "1", "2", "3", "5");
    static final Setting THICK = new Setting("crosshair.thick", "Thickness", 0, "1", "2", "3");
    static final Setting CROSS_COLOR = new Setting("crosshair.color", "Color", 2, COLOR_NAMES);
    static final Setting HIT_COLOR = new Setting("hit.color", "Color", 3, COLOR_NAMES);
    static final Setting BLUR = new Setting("blur.amount", "Amount", 1, "Low", "Medium", "High");
    static final Setting ZOOM = new Setting("zoom.amount", "Zoom", 1, "2x", "3x", "4x", "6x");
    static final Setting HAT_COLOR = new Setting("hat.color", "Color", 1, COLOR_NAMES);
    static final Setting HALO_COLOR = new Setting("halo.color", "Color", 4, COLOR_NAMES);

    int get() {
        int i = LiteClient.cfg.get("options", key, initial).getInt();
        return i < 0 || i >= choices.length ? initial : i;
    }

    void next() {
        LiteClient.cfg.get("options", key, initial).set((get() + 1) % choices.length);
        LiteClient.cfg.save();
    }

    String text() {
        return label + ": " + choices[get()];
    }
}
