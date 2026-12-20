package pl.kuna.bindwheel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.Objects;

/** All file access is local. Never replace a broken file without first preserving it. */
final class Bindings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting()
            .setStrictness(Strictness.STRICT).disableHtmlEscaping().create();
    private record Settings(int version, Binding[] slots, Style appearance, Subwheel[] subwheels, String language) {}
    private UiLanguage language = UiLanguage.AUTO;
    private final Path path;
    private Style style = Style.DEFAULT;
    private Binding[] slots;
    private Subwheel[] groups = new Subwheel[Wheel.SLOTS];
    private boolean legacy;
    private boolean needsBackup;

    Bindings(Path path) {
        this.path = path;
        if (Files.notExists(path)) {
            slots = Binding.examples();
            return;
        }
        try {
            if (Files.size(path) > 262144) throw new IOException("Large config");
            Settings settings = JSON.fromJson(Files.readString(path), Settings.class);
            if (settings == null || (settings.version != 1 && settings.version != 2) || settings.slots == null
                    || settings.slots.length != Wheel.SLOTS
                    || Arrays.stream(settings.slots).anyMatch(Objects::isNull)) {
                throw new IOException("Unknown config");
            }
            legacy = settings.version == 1;
            if (!legacy) {
                if (settings.subwheels == null || settings.subwheels.length != Wheel.SLOTS)
                    throw new IOException("Invalid subwheels");
                groups = settings.subwheels;
            }
            slots = settings.slots;
            language = UiLanguage.fromConfig(settings.language);
            if (settings.appearance != null) style = settings.appearance;
        } catch (IOException | RuntimeException badFile) {
            needsBackup = true;
            slots = new Binding[Wheel.SLOTS];
            Arrays.fill(slots, Binding.blank());
        }
    }

    Binding get(int slot) { return slots[slot]; }
    Subwheel group(int slot) { return groups[slot]; }
    WheelItem item(int page, int slot) {
        if (page != Wheel.ROOT) return groups[page].items().get(slot);
        Subwheel group = groups[slot];
        return group != null && group.enabled() ? group : slots[slot];
    }
    boolean recovered() { return needsBackup; }
    Style style() { return style; }
    UiLanguage language() { return language; }
    String tr(String key) { return language.text(key); }
    String label(int page, int slot) {
        WheelItem entry = item(page, slot);
        return page == Wheel.ROOT && entry instanceof Binding b && b.isExample(slot)
                ? tr("sample." + slot) : entry.label();
    }
    void updateStyle(Style next) throws IOException { updatePreferences(next, language); }
    void updatePreferences(Style next, UiLanguage selected) throws IOException {
        save(slots, Objects.requireNonNull(next), groups, Objects.requireNonNull(selected));
    }

    void updateGroup(int slot, Subwheel group) throws IOException {
        Subwheel[] changed = groups.clone();
        changed[slot] = Objects.requireNonNull(group);
        save(slots, style, changed, language);
    }

    void update(int page, int slot, Binding binding) throws IOException {
        if (page == Wheel.ROOT) update(slot, binding);
        else updateGroup(page, groups[page].edited(slot, binding));
    }

    void update(int slot, Binding binding) throws IOException {
        Binding[] edited = slots.clone();
        edited[slot] = Objects.requireNonNull(binding);
        Subwheel[] changed = groups.clone();
        if (changed[slot] != null) changed[slot] = changed[slot].disabled();
        save(edited, style, changed, language);
    }

    private void save(Binding[] edited, Style newStyle, Subwheel[] nextGroups, UiLanguage selected) throws IOException {
        Path dir = path.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path staging = Files.createTempFile(dir, "bindwheel-", ".tmp");
        try {
            Files.writeString(staging, JSON.toJson(new Settings(2, edited, newStyle, nextGroups, selected.code)) + "\n");
            if ((needsBackup || legacy) && Files.exists(path)) {
                String suffix = legacy ? ".v1." : ".";
                Files.copy(path, path.resolveSibling(path.getFileName() + suffix + System.currentTimeMillis() + ".bak"));
            }
            try {
                Files.move(staging, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(staging, path, StandardCopyOption.REPLACE_EXISTING);
            }
            slots = edited;
            groups = nextGroups;
            language = selected;
            legacy = false;
            style = newStyle;
            needsBackup = false;
        } finally {
            Files.deleteIfExists(staging);
        }
    }
}
