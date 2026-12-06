package loadouthud.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class LoadoutSettingsScreen extends Screen {

    private static final class Slider {
        final String label;
        final String suffix;
        final int min;
        final int max;
        final IntSupplier getter;
        final IntConsumer setter;
        int x;
        int y;
        int w;
        final int h = 20;

        Slider(String label, String suffix, int min, int max, IntSupplier getter, IntConsumer setter) {
            this.label = label;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.getter = getter;
            this.setter = setter;
        }

        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        void setFromMouse(double mx) {
            double ratio = (mx - x) / (double) w;
            ratio = Math.max(0.0, Math.min(1.0, ratio));
            setter.accept(min + (int) Math.round(ratio * (max - min)));
        }

        double ratio() {
            return (getter.getAsInt() - min) / (double) (max - min);
        }
    }

    private final List<Slider> sliders = new ArrayList<>();
    private Button enabledButton;
    private Button shadowButton;
    private Button backgroundButton;
    private Button prefixButton;

    private Slider activeSlider = null;
    private boolean draggingHud = false;
    private double grabX = 0;
    private double grabY = 0;

    public LoadoutSettingsScreen() {
        super(Component.literal("Loadout HUD"));
    }

    @Override
    protected void init() {
        sliders.clear();

        int cx = this.width / 2;
        int left = cx - 100;
        int top = Math.max(4, this.height / 2 - 100);
        int row = 24;

        enabledButton = Button.builder(Component.literal(""), b -> {
            LoadoutConfig.enabled = !LoadoutConfig.enabled;
            refreshLabels();
            LoadoutConfig.save();
        }).bounds(left, top, 200, 20).build();
        this.addRenderableWidget(enabledButton);

        shadowButton = Button.builder(Component.literal(""), b -> {
            LoadoutConfig.shadow = !LoadoutConfig.shadow;
            refreshLabels();
            LoadoutConfig.save();
        }).bounds(left, top + row, 98, 20).build();
        this.addRenderableWidget(shadowButton);

        backgroundButton = Button.builder(Component.literal(""), b -> {
            LoadoutConfig.background = !LoadoutConfig.background;
            refreshLabels();
            LoadoutConfig.save();
        }).bounds(left + 102, top + row, 98, 20).build();
        this.addRenderableWidget(backgroundButton);

        prefixButton = Button.builder(Component.literal(""), b -> {
            LoadoutConfig.prefix = !LoadoutConfig.prefix;
            refreshLabels();
            LoadoutConfig.save();
        }).bounds(left, top + row * 2, 98, 20).build();
        this.addRenderableWidget(prefixButton);

        Button resetButton = Button.builder(Component.literal("Zurücksetzen"), b -> {
            LoadoutConfig.resetLook();
            refreshLabels();
            LoadoutConfig.save();
        }).bounds(left + 102, top + row * 2, 98, 20).build();
        this.addRenderableWidget(resetButton);

        sliders.add(new Slider("Rot", "", 0, 255, () -> LoadoutConfig.red, v -> LoadoutConfig.red = v));
        sliders.add(new Slider("Grün", "", 0, 255, () -> LoadoutConfig.green, v -> LoadoutConfig.green = v));
        sliders.add(new Slider("Blau", "", 0, 255, () -> LoadoutConfig.blue, v -> LoadoutConfig.blue = v));
        sliders.add(new Slider("Größe", "%", 50, 400, () -> LoadoutConfig.scalePercent, v -> LoadoutConfig.scalePercent = v));

        int sliderTop = top + row * 3;
        for (int i = 0; i < sliders.size(); i++) {
            Slider s = sliders.get(i);
            s.x = left;
            s.y = sliderTop + i * row;
            s.w = 200;
        }

        Button doneButton = Button.builder(Component.literal("Fertig"), b -> this.onClose())
                .bounds(left, sliderTop + sliders.size() * row, 200, 20).build();
        this.addRenderableWidget(doneButton);

        refreshLabels();
    }

    private void refreshLabels() {
        enabledButton.setMessage(Component.literal("Anzeige: " + (LoadoutConfig.enabled ? "AN" : "AUS")));
        shadowButton.setMessage(Component.literal("Schatten: " + (LoadoutConfig.shadow ? "AN" : "AUS")));
        backgroundButton.setMessage(Component.literal("Hintergrund: " + (LoadoutConfig.background ? "AN" : "AUS")));
        prefixButton.setMessage(Component.literal("Präfix: " + (LoadoutConfig.prefix ? "AN" : "AUS")));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        LoadoutHud.lastScreenFrame = System.currentTimeMillis();
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        Minecraft mc = Minecraft.getInstance();

        for (Slider s : sliders) {
            graphics.fill(s.x, s.y, s.x + s.w, s.y + s.h, 0xFF000000);
            graphics.fill(s.x + 1, s.y + 1, s.x + s.w - 1, s.y + s.h - 1, 0xFF3C3C3C);
            int filled = (int) Math.round((s.w - 2) * s.ratio());
            graphics.fill(s.x + 1, s.y + 1, s.x + 1 + filled, s.y + s.h - 1, 0xFF4A7FD0);

            String label = s.label + ": " + s.getter.getAsInt() + s.suffix;
            int textX = s.x + (s.w - mc.font.width(label)) / 2;
            graphics.text(mc.font, label, textX, s.y + 6, 0xFFFFFFFF, true);
        }

        String hint = "Anzeige mit der Maus verschieben";
        graphics.text(mc.font, hint, (this.width - mc.font.width(hint)) / 2, this.height - 14, 0xFFAAAAAA, true);

        String text = LoadoutConfig.sampleText();
        int w = LoadoutHud.width(mc, text);
        int h = LoadoutHud.height();
        int x = LoadoutHud.clampX(mc, LoadoutConfig.x, w);
        int y = LoadoutHud.clampY(mc, LoadoutConfig.y, h);
        LoadoutHud.draw(graphics, mc, text, x, y);
    }

    private boolean hudHit(double mx, double my) {
        Minecraft mc = Minecraft.getInstance();
        String text = LoadoutConfig.sampleText();
        int w = LoadoutHud.width(mc, text);
        int h = LoadoutHud.height();
        int x = LoadoutHud.clampX(mc, LoadoutConfig.x, w);
        int y = LoadoutHud.clampY(mc, LoadoutConfig.y, h);
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        double mx = event.x();
        double my = event.y();

        for (Slider s : sliders) {
            if (s.contains(mx, my)) {
                activeSlider = s;
                s.setFromMouse(mx);
                return true;
            }
        }

        if (hudHit(mx, my)) {
            Minecraft mc = Minecraft.getInstance();
            String text = LoadoutConfig.sampleText();
            int w = LoadoutHud.width(mc, text);
            int h = LoadoutHud.height();
            LoadoutConfig.x = LoadoutHud.clampX(mc, LoadoutConfig.x, w);
            LoadoutConfig.y = LoadoutHud.clampY(mc, LoadoutConfig.y, h);
            grabX = mx - LoadoutConfig.x;
            grabY = my - LoadoutConfig.y;
            draggingHud = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double offsetX, double offsetY) {
        if (activeSlider != null) {
            activeSlider.setFromMouse(event.x());
            return true;
        }
        if (draggingHud) {
            Minecraft mc = Minecraft.getInstance();
            String text = LoadoutConfig.sampleText();
            int w = LoadoutHud.width(mc, text);
            int h = LoadoutHud.height();
            int newX = (int) Math.round(event.x() - grabX);
            int newY = (int) Math.round(event.y() - grabY);
            LoadoutConfig.x = LoadoutHud.clampX(mc, newX, w);
            LoadoutConfig.y = LoadoutHud.clampY(mc, newY, h);
            return true;
        }
        return super.mouseDragged(event, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean wasActive = draggingHud || activeSlider != null;
        draggingHud = false;
        activeSlider = null;
        if (wasActive) {
            LoadoutConfig.save();
            return true;
        }
        return super.mouseReleased(event);
    }
}
