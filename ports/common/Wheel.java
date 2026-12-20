package pl.kuna.bindwheel;

/** All angles are clockwise from twelve o'clock. The screen and tests share the same hit zones. */
final class Wheel {
    private final int cx;
    private final int cy;
    private final int r;
    public int cx() { return cx; }
    public int cy() { return cy; }
    public int r() { return r; }
    Wheel(int cx, int cy, int r) {
        this.cx = cx;
        this.cy = cy;
        this.r = r;
    }

    static final int SLOTS = 8;
    static final int ROOT = -1;
    static final double STEP = 2 * Math.PI / SLOTS;
    static final double INNER = .4375;
    static final double OUTER = .9453125;
    static final double GAP = .013;
    static final int LEFT = 0, RIGHT = 1;

    static Wheel fit(int w, int h, Style style) {
        int room = Math.min((w - 6) / 2, (h - (style.hints() ? 32 : 6)) / 2);
        int target = Math.round(Math.min(146, Math.min(w, h) * .366f) * style.size() / 100f);
        return new Wheel(w / 2, h / 2, Math.max(1, Math.min(room, Math.max(target, 64))));
    }

    int xAt(int slot, double distance) { return cx + (int)Math.round(Math.sin(slot * STEP) * distance * r); }
    int yAt(int slot, double distance) { return cy - (int)Math.round(Math.cos(slot * STEP) * distance * r); }

    int pick(double x, double y) {
        double dx = x - cx, dy = y - cy;
        double d = Math.hypot(dx, dy) / r;
        if (!Double.isFinite(d) || d <= INNER || d >= OUTER) return -1;
        double angle = Math.atan2(dx, -dy);
        int nearest = (int)Math.round(angle / STEP);
        if (Math.abs(angle - nearest * STEP) >= STEP / 2 - GAP) return -1;
        return Math.floorMod(nearest, SLOTS);
    }

    enum Kind { IGNORE, CLOSE, EDIT, STYLE, ENTER, BACK, SEND }
    static final class Action {
        private final Kind kind;
        private final int slot;
        private final String payload;
        public Kind kind() { return kind; }
        public int slot() { return slot; }
        public String payload() { return payload; }
        Action(Kind kind, int slot, String payload) {
            this.kind = kind;
            this.slot = slot;
            this.payload = payload;
        }
    }

    /** Navigation stays in one screen. Only a separate click on a leaf can send a command. */
    static final class Session {
        private boolean ended;
        private int page = ROOT;
        int page() { return page; }
        void cancel() { ended = true; }

        Action click(Wheel wheel, Bindings slots, boolean held, double x, double y, int button) {
            if (ended) return new Action(Kind.IGNORE, -1, "");
            if (!held) {
                cancel();
                return new Action(Kind.CLOSE, -1, "");
            }
            int index = wheel.pick(x, y);
            boolean inCenter = Math.hypot(x - wheel.cx, y - wheel.cy) <= INNER * wheel.r;
            if (button == LEFT && inCenter && page != ROOT) {
                page = ROOT;
                return new Action(Kind.BACK, -1, "");
            }
            if (button == RIGHT && inCenter) {
                cancel();
                return new Action(Kind.STYLE, -1, "");
            }
            if (index >= 0 && button == RIGHT) {
                cancel();
                return new Action(Kind.EDIT, index, "");
            }
            if (index >= 0 && button == LEFT) {
                WheelItem item = slots.item(page, index);
                if (item instanceof Subwheel) {
                    page = index;
                    return new Action(Kind.ENTER, index, "");
                }
                if (item instanceof Binding && !item.empty()) {
                    cancel();
                    return new Action(Kind.SEND, index, ((Binding)item).command().substring(1));
                }
            }
            return new Action(Kind.IGNORE, -1, "");
        }
    }

    /** Consume the initial press even if the player is typing or another screen has focus. */
    static final class Trigger {
        private boolean down;
        boolean poll(boolean held, boolean pressed, boolean allowed) {
            boolean open = held && !down && pressed && allowed;
            down = held;
            return open;
        }
        void released() { down = false; }
    }
}
