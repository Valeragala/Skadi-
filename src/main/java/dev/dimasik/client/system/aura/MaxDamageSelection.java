package dev.dimasik.client.system.aura;

import java.util.ArrayList;
import java.util.List;

/** Exact display names captured from hands, or the original DLC text filter. */
public final class MaxDamageSelection {
    private final List<String> names = new ArrayList<>();
    private String filter = "";

    public List<String> names() { return List.copyOf(names); }
    public String filter() { return filter; }
    public boolean hasSelection() { return !names.isEmpty() || !filter.isEmpty(); }

    public boolean matches(String name) {
        String normalized = MaxDamageText.normalize(name);
        return names.stream().anyMatch(saved -> MaxDamageText.normalize(saved).equals(normalized));
    }

    public boolean add(String name) {
        String cleaned = MaxDamageText.clean(name);
        if (cleaned.isEmpty() || matches(cleaned)) return false;
        names.add(cleaned);
        filter = "";
        return true;
    }

    public boolean remove(String name) {
        String normalized = MaxDamageText.normalize(name);
        return names.removeIf(saved -> MaxDamageText.normalize(saved).equals(normalized));
    }

    public void setFilter(String value) {
        clear();
        filter = MaxDamageText.filter(value);
    }

    public void clear() {
        names.clear();
        filter = "";
    }
}
