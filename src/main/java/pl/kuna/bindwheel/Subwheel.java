package pl.kuna.bindwheel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

record Subwheel(String label, int icon, boolean enabled, List<Binding> items) implements WheelItem {
    Subwheel {
        Binding.checkText(Objects.requireNonNull(label));
        label = label.strip();
        if (label.isBlank() || label.length() > Binding.MAX_LABEL)
            throw new IllegalArgumentException("error.group");
        if (icon < 0 || icon >= Binding.ICONS)
            throw new IllegalArgumentException("error.icon");
        items = List.copyOf(items);
        if (items.size() != Wheel.SLOTS) throw new IllegalArgumentException("error.count");
    }

    @Override public boolean empty() { return false; }

    Subwheel disabled() { return new Subwheel(label, icon, false, items); }

    Subwheel edited(int slot, Binding binding) {
        var changed = new ArrayList<>(items);
        changed.set(slot, binding);
        return new Subwheel(label, icon, enabled, changed);
    }

    int used() {
        int n = 0;
        for (Binding item : items) if (!item.empty()) n++;
        return n;
    }
}
