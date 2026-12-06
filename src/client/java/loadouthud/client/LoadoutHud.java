package loadouthud.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class LoadoutHud {

    private static final int PAD = 2;
    private static final int TEXT_HEIGHT = 9;

    /** Zeitstempel des Einstellungsbildschirms: solange er offen ist, zeichnet das HUD nicht doppelt. */
    public static volatile long lastScreenFrame = 0L;

    private LoadoutHud() {
    }

    public static int width(Minecraft mc, String text) {
        int base = mc.font.width(text) + (LoadoutConfig.background ? 2 * PAD : 0);
        return (int) Math.ceil(base * LoadoutConfig.scale());
    }

    public static int height() {
        int base = TEXT_HEIGHT + (LoadoutConfig.background ? 2 * PAD : 0);
        return (int) Math.ceil(base * LoadoutConfig.scale());
    }

    public static int clampX(Minecraft mc, int x, int w) {
        int max = mc.getWindow().getGuiScaledWidth() - w;
        return Math.max(0, Math.min(max, x));
    }

    public static int clampY(Minecraft mc, int y, int h) {
        int max = mc.getWindow().getGuiScaledHeight() - h;
        return Math.max(0, Math.min(max, y));
    }

    public static void draw(GuiGraphicsExtractor graphics, Minecraft mc, String text, int x, int y) {
        float s = LoadoutConfig.scale();
        int textWidth = mc.font.width(text);

        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(s, s);

        int offsetX = 0;
        int offsetY = 0;
        if (LoadoutConfig.background) {
            graphics.fill(0, 0, textWidth + 2 * PAD, TEXT_HEIGHT + 2 * PAD, 0x90000000);
            offsetX = PAD;
            offsetY = PAD;
        }
        graphics.text(mc.font, text, offsetX, offsetY, LoadoutConfig.argb(), LoadoutConfig.shadow);

        graphics.pose().popMatrix();
    }

    /** Das eigentliche HUD-Element. */
    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!LoadoutConfig.enabled) {
            return;
        }
        if (System.currentTimeMillis() - lastScreenFrame < 150L) {
            return;
        }
        String text = LoadoutConfig.text();
        if (text == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = width(mc, text);
        int h = height();
        int x = clampX(mc, LoadoutConfig.x, w);
        int y = clampY(mc, LoadoutConfig.y, h);
        draw(graphics, mc, text, x, y);
    }
}
