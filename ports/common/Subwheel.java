package pl.kuna.bindwheel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class Subwheel implements WheelItem {
    private final String label;
    private final int icon;
    private final boolean enabled;
    private final List<Binding> items;
    public String label() { return label; }
    public int icon() { return icon; }
    public boolean enabled() { return enabled; }
    public List<Binding> items() { return items; }

    Subwheel(String label, int icon, boolean enabled, List<Binding> items) {
        Binding.checkText(Objects.requireNonNull(label));
        label = label.trim();
        if (label.trim().isEmpty() || label.length() > Binding.MAX_LABEL)
            throw new IllegalArgumentException("error.group");
        if (icon < 0 || icon >= Binding.ICONS)
            throw new IllegalArgumentException("error.icon");
        for (Binding item : items) Objects.requireNonNull(item);
        items = java.util.Collections.unmodifiableList(new ArrayList<>(items));
        if (items.size() != Wheel.SLOTS) throw new IllegalArgumentException("error.count");
        this.label = label;
        this.icon = icon;
        this.enabled = enabled;
        this.items = items;

    }

    @Override public boolean empty() { return false; }

    Subwheel disabled() { return new Subwheel(label, icon, false, items); }

    Subwheel edited(int slot, Binding binding) {
        List<Binding> changed = new ArrayList<>(items);
        changed.set(slot, binding);
        return new Subwheel(label, icon, enabled, changed);
    }

    int used() {
        int n = 0;
        for (Binding item : items) if (!item.empty()) n++;
        return n;
    }
}
