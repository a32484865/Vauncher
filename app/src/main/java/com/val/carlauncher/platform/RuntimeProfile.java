package com.val.carlauncher.platform;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

/** Registered modules appear in stable activation order, independent of connection state. */
public final class RuntimeProfile {
    public enum Stage { Beta, Release }
    private final String device;
    private final Map<String,Stage> active = new LinkedHashMap<>();

    public RuntimeProfile(String device) { this.device = device; }

    public void register(String id, Stage stage) {
        if (stage == null || !id.matches("[A-Z][A-Z0-9]*") || active.containsKey(id))
            throw new IllegalArgumentException(id);
        active.put(id, stage);
    }

    public boolean has(String id) { return active.containsKey(id); }

    public String format(int width, int height) {
        StringBuilder out = new StringBuilder(device);
        int beta = 0;
        for (Map.Entry<String,Stage> entry : active.entrySet()) {
            out.append('-').append(entry.getKey());
            if (entry.getValue() == Stage.Beta) beta++;
        }
        if (active.isEmpty()) out.append("-None");
        out.append('-').append(width).append('x').append(height).append('-');
        if (active.isEmpty()) return out.append("NA").toString();
        if (active.size() == 1) return out.append(active.values().iterator().next()).toString();
        return out.append(beta).append('b').append(active.size() - beta).append('r').toString();
    }

    public static String identify(String tw, String fota) {
        String version = tw.trim().isEmpty() ? fota : tw;
        String token = version.trim().toUpperCase(Locale.ROOT).split("[._ -]", 2)[0];
        return token.matches("TS[0-9]+") ? token + "ser" : "Generic";
    }
}
