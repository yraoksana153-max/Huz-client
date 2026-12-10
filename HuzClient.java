package com.huz.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class HuzClient implements ClientModInitializer {
    public static ClientConfig CONFIG;
    private static KeyBinding openMenu;
    private static final Map<String, Boolean> previousBindState = new HashMap<>();

    @Override
    public void onInitializeClient() {
        CONFIG = ClientConfig.load();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.huzclient.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen instanceof HuzScreen) client.setScreen(null);
                else client.setScreen(new HuzScreen());
            }
            if (client.player == null || client.getWindow() == null || client.currentScreen != null) return;
            long window = client.getWindow().getHandle();
            CONFIG.modules.forEach((name, module) -> {
                if (module.bind < 0) return;
                boolean down = GLFW.glfwGetKey(window, module.bind) == GLFW.GLFW_PRESS;
                boolean wasDown = previousBindState.getOrDefault(name, false);
                if (down && !wasDown) {
                    module.enabled = !module.enabled;
                    CONFIG.save();
                }
                previousBindState.put(name, down);
            });
        });

        HudElementRegistry.addLast(Identifier.of("huzclient", "active_modules"), (drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!CONFIG.hudEnabled || client.player == null || client.options.hudHidden) return;
            int x = 7;
            int y = 7;
            drawContext.drawTextWithShadow(client.textRenderer, Text.literal("HUZ CLIENT"), x, y, 0xFFB78CFF);
            y += 12;
            for (Map.Entry<String, ClientConfig.Module> entry : CONFIG.modules.entrySet()) {
                if (!entry.getValue().enabled) continue;
                drawContext.drawTextWithShadow(client.textRenderer,
                        Text.literal(entry.getKey() + "  ON"), x, y, 0xFF55FF77);
                y += 11;
            }
        });
    }
}
