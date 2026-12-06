package loadouthud.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

public class LoadoutHUDClient implements ClientModInitializer {

    private static final Pattern EQUIPPED =
            Pattern.compile("You equipped (.+?)!? \\((\\d+)\\)");

    private static volatile boolean openRequested = false;

    @Override
    public void onInitializeClient() {
        LoadoutConfig.load();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) {
                return;
            }
            Matcher m = EQUIPPED.matcher(message.getString());
            if (m.find()) {
                String name = m.group(1).trim();
                String slot = m.group(2);
                if (!name.equals(LoadoutConfig.lastName) || !slot.equals(LoadoutConfig.lastSlot)) {
                    LoadoutConfig.lastName = name;
                    LoadoutConfig.lastSlot = slot;
                    LoadoutConfig.save();
                }
            }
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("loadouthud", "loadout"),
                LoadoutHud::extract);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("whatloadout")
                    .executes(context -> {
                        openRequested = true;
                        return 1;
                    })
                    .then(ClientCommands.literal("gui")
                            .executes(context -> {
                                openRequested = true;
                                return 1;
                            })));
        });

        // Der Screen wird erst im naechsten Tick geoeffnet, damit der Chat ihn nicht wieder schliesst.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openRequested) {
                openRequested = false;
                openScreen(client, new LoadoutSettingsScreen());
            }
        });
    }

    /** Oeffnet einen Screen. Per Reflection, weil setScreen zwischen 26.x-Versionen umbenannt/verschoben wurde. */
    private static void openScreen(Minecraft mc, Screen screen) {
        List<Object> targets = new ArrayList<>();
        targets.add(mc);
        try {
            Field guiField = Minecraft.class.getField("gui");
            Object gui = guiField.get(mc);
            if (gui != null) {
                targets.add(gui);
            }
        } catch (ReflectiveOperationException ignored) {
            // kein oeffentliches Feld "gui": nur Minecraft selbst probieren
        }

        String[] names = {"setScreenAndShow", "setScreen"};
        for (Object target : targets) {
            for (String name : names) {
                for (Method method : target.getClass().getMethods()) {
                    if (method.getName().equals(name)
                            && method.getParameterCount() == 1
                            && method.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
                        try {
                            method.invoke(target, screen);
                            return;
                        } catch (ReflectiveOperationException ignored) {
                            // naechsten Kandidaten probieren
                        }
                    }
                }
            }
        }
        System.err.println("[LoadoutHud] Konnte den Einstellungsbildschirm nicht oeffnen.");
    }
}
