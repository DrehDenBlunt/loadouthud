package loadouthud.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

public final class LoadoutConfig {

    public static boolean enabled = true;
    public static int x = 4;
    public static int y = 4;
    public static int red = 255;
    public static int green = 255;
    public static int blue = 255;
    public static int scalePercent = 100;
    public static boolean shadow = true;
    public static boolean background = false;
    public static boolean prefix = true;
    public static String lastName = "";
    public static String lastSlot = "";

    private LoadoutConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("loadouthud.properties");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException e) {
            return;
        }
        enabled = bool(p, "enabled", true);
        x = num(p, "x", 4, -10000, 10000);
        y = num(p, "y", 4, -10000, 10000);
        red = num(p, "red", 255, 0, 255);
        green = num(p, "green", 255, 0, 255);
        blue = num(p, "blue", 255, 0, 255);
        scalePercent = num(p, "scalePercent", 100, 50, 400);
        shadow = bool(p, "shadow", true);
        background = bool(p, "background", false);
        prefix = bool(p, "prefix", true);
        lastName = p.getProperty("lastName", "");
        lastSlot = p.getProperty("lastSlot", "");
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("x", String.valueOf(x));
        p.setProperty("y", String.valueOf(y));
        p.setProperty("red", String.valueOf(red));
        p.setProperty("green", String.valueOf(green));
        p.setProperty("blue", String.valueOf(blue));
        p.setProperty("scalePercent", String.valueOf(scalePercent));
        p.setProperty("shadow", String.valueOf(shadow));
        p.setProperty("background", String.valueOf(background));
        p.setProperty("prefix", String.valueOf(prefix));
        p.setProperty("lastName", lastName);
        p.setProperty("lastSlot", lastSlot);
        try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            p.store(writer, "Loadout HUD");
        } catch (IOException e) {
            System.err.println("[LoadoutHud] Konnte Config nicht speichern: " + e.getMessage());
        }
    }

    /** Setzt Aussehen und Position zurueck, das zuletzt erkannte Loadout bleibt erhalten. */
    public static void resetLook() {
        enabled = true;
        x = 4;
        y = 4;
        red = 255;
        green = 255;
        blue = 255;
        scalePercent = 100;
        shadow = true;
        background = false;
        prefix = true;
    }

    /** Anzeigetext oder null, falls noch kein Loadout erkannt wurde. */
    public static String text() {
        if (lastName.isEmpty()) {
            return null;
        }
        String core = lastSlot.isEmpty() ? lastName : lastName + " (" + lastSlot + ")";
        return prefix ? "Loadout: " + core : core;
    }

    /** Wie text(), aber mit Beispieltext fuer die Vorschau im Einstellungsbildschirm. */
    public static String sampleText() {
        String t = text();
        if (t != null) {
            return t;
        }
        return prefix ? "Loadout: FARMING (2)" : "FARMING (2)";
    }

    public static int argb() {
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    public static float scale() {
        return scalePercent / 100.0f;
    }

    private static int num(Properties p, String key, int def, int min, int max) {
        try {
            int v = Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim());
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean bool(Properties p, String key, boolean def) {
        return Boolean.parseBoolean(p.getProperty(key, String.valueOf(def)).trim());
    }
}
