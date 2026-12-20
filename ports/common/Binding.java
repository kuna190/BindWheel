package pl.kuna.bindwheel;

import java.util.Objects;

/** A single local command. The displayed value includes its leading slash. */
final class Binding implements WheelItem {
    private final String label;
    private final String command;
    private final int icon;
    public String label() { return label; }
    public String command() { return command; }
    public int icon() { return icon; }

    @Override public int hashCode() { return java.util.Objects.hash(label, command, icon); }
    @Override public boolean equals(Object other) {
        if (!(other instanceof Binding)) return false;
        Binding b = (Binding)other;
        return java.util.Objects.equals(label, b.label) &&
                java.util.Objects.equals(command, b.command) &&
                icon == b.icon;
    }

    static final int ICONS = 20;
    static final int MAX_LABEL = 24;
    static final int MAX_COMMAND = 256;
    static final int PLUS = 15;

    Binding(String label, String command, int icon) {
        Objects.requireNonNull(label);
        Objects.requireNonNull(command);
        checkText(label);
        checkText(command);
        label = label.trim();
        command = command.trim();
        if (icon < 0 || icon >= ICONS || label.length() > MAX_LABEL) {
            throw new IllegalArgumentException("error.label");
        }
        if (command.isEmpty()) {
            if (!label.isEmpty()) throw new IllegalArgumentException("error.missing");
            icon = PLUS;
        } else {
            if (!command.startsWith("/")) command = "/" + command;
            if (command.length() > MAX_COMMAND) throw new IllegalArgumentException("error.length");
            if (command.substring(1).trim().isEmpty() || Character.isWhitespace(command.charAt(1))
                    || command.chars().allMatch(c -> c == '/')) {
                throw new IllegalArgumentException("error.command");
            }
            if (label.isEmpty()) {
                String first = command.substring(1).split("\\s+", 2)[0];
                label = first.substring(0, first.offsetByCodePoints(0,
                        Math.min(12, first.codePointCount(0, first.length()))));
            }
        }
        this.label = label;
        this.command = command;
        this.icon = icon;

    }

    static void checkText(String value) {
        if (value.codePoints().anyMatch(c -> Character.isISOControl(c)
                || c == 0xA7 || c == 0x2028 || c == 0x2029 || c >= 0xD800 && c <= 0xDFFF)) {
            throw new IllegalArgumentException("error.text");
        }
    }

    @Override public boolean empty() { return command.isEmpty(); }

    static Binding blank() { return new Binding("", "", PLUS); }

    private static final String[] COMMANDS = {"/spawn", "/bestiary", "/stellium", "/is", "/ec", "/ah", "/bal", "/warp"};
    static Binding[] examples() {
        Binding[] slots = new Binding[COMMANDS.length];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new Binding(UiLanguage.ENGLISH.text("sample." + i), COMMANDS[i], i);
        }
        return slots;
    }

    // Both the 1.0/1.1 Polish defaults and fresh English defaults are display-only translations.
    boolean isExample(int slot) {
        if (icon != slot || !command.equals(COMMANDS[slot])) return false;
        String key = "sample." + slot;
        return label.equals(UiLanguage.ENGLISH.text(key)) || label.equals(UiLanguage.POLISH.text(key));
    }
}
