package com.huz.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;


public final class HuzScreen extends Screen {
    private String selected = null;
    private boolean configsPage = false;
    private boolean waitingForBind = false;
    private String bindTarget = null;
    private TextFieldWidget profileName;

    public HuzScreen() { super(Text.literal("HUZ CLIENT")); }

    @Override
    protected void init() {
        int panelW = 270;
        int left = (width - panelW) / 2;
        int top = Math.max(18, (height - 270) / 2);
        if (configsPage) {
            profileName = new TextFieldWidget(textRenderer, left + 20, top + 58, panelW - 40, 20, Text.literal("Имя конфига"));
            profileName.setMaxLength(32);
            profileName.setText(HuzClient.CONFIG.activeProfile);
            addDrawableChild(profileName);
            addButton(left + 20, top + 88, panelW - 40, 22, "Сохранить конфиг", b -> {
                HuzClient.CONFIG.saveProfile(profileName.getText()); rebuildWidgets();
            });
            addButton(left + 20, top + 116, panelW - 40, 22, "Загрузить конфиг", b -> {
                HuzClient.CONFIG.loadProfile(profileName.getText()); selected = null; configsPage = false; rebuildWidgets();
            });
            addButton(left + 20, top + 144, panelW - 40, 22, "← Назад", b -> { configsPage = false; rebuildWidgets(); });
            return;
        }
        if (selected == null) {
            int y = top + 48;
            for (String name : HuzClient.CONFIG.modules.keySet()) {
                ClientConfig.Module module = HuzClient.CONFIG.modules.get(name);
                addButton(left + 18, y, panelW - 36, 23,
                        name + "  [" + (module.enabled ? "ON" : "OFF") + "]  ›", b -> { selected = name; rebuildWidgets(); });
                y += 29;
            }
            addButton(left + 18, y + 3, panelW - 36, 22,
                    "HUD: " + (HuzClient.CONFIG.hudEnabled ? "ВКЛ" : "ВЫКЛ"), b -> {
                        HuzClient.CONFIG.hudEnabled = !HuzClient.CONFIG.hudEnabled; HuzClient.CONFIG.save(); rebuildWidgets();
                    });
            addButton(left + 18, y + 30, panelW - 36, 22, "Configs", b -> { configsPage = true; rebuildWidgets(); });
        } else {
            ClientConfig.Module m = HuzClient.CONFIG.modules.get(selected);
            addButton(left + 15, top + 42, 100, 21, "← Назад", b -> { selected = null; waitingForBind = false; rebuildWidgets(); });
            addButton(left + 15, top + 70, panelW - 30, 22, "Функция: " + (m.enabled ? "ВКЛ" : "ВЫКЛ"), b -> {
                m.enabled = !m.enabled; HuzClient.CONFIG.save(); rebuildWidgets();
            });
            addButton(left + 15, top + 98, panelW - 30, 22, "Bind: " + (waitingForBind ? "Нажми клавишу..." : keyName(m.bind)), b -> {
                waitingForBind = true; bindTarget = selected; rebuildWidgets();
            });
            addButton(left + 15, top + 126, panelW - 30, 22, "Задержка: " + m.delayMs + " ms  (−10)", b -> {
                m.delayMs = Math.max(0, m.delayMs - 10); HuzClient.CONFIG.save(); rebuildWidgets();
            });
            addButton(left + 15, top + 154, panelW - 30, 22, "Задержка +10 ms", b -> {
                m.delayMs = Math.min(1000, m.delayMs + 10); HuzClient.CONFIG.save(); rebuildWidgets();
            });
            addButton(left + 15, top + 182, panelW - 30, 22, String.format("Дистанция: %.1f  (−0.5)", m.range), b -> {
                m.range = Math.max(1, m.range - .5); HuzClient.CONFIG.save(); rebuildWidgets();
            });
            addButton(left + 15, top + 210, panelW - 30, 22, "Дистанция +0.5", b -> {
                m.range = Math.min(12, m.range + .5); HuzClient.CONFIG.save(); rebuildWidgets();
            });
            if (selected.equals("Auto Totem")) {
                addButton(left + 15, top + 238, panelW - 30, 22, "Порог HP: " + m.health + "  (+1)", b -> {
                    m.health = m.health >= 20 ? 1 : m.health + 1; HuzClient.CONFIG.save(); rebuildWidgets();
                });
            }
            if (selected.equals("Auto Minecart")) {
                addButton(left + 15, top + 238, panelW - 30, 22,
                        "Авто-рельсы: " + (m.autoPlaceRails ? "ВКЛ" : "ВЫКЛ"), b -> {
                    m.autoPlaceRails = !m.autoPlaceRails; HuzClient.CONFIG.save(); rebuildWidgets();
                });
                addButton(left + 15, top + 266, panelW - 30, 22,
                        "Активация огненной стрелой: " + (m.flamingArrowActivation ? "ВКЛ" : "ВЫКЛ"), b -> {
                    m.flamingArrowActivation = !m.flamingArrowActivation; HuzClient.CONFIG.save(); rebuildWidgets();
                });
            }
        }
    }

    private void addButton(int x, int y, int w, int h, String label, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, h).build());
    }

    private static String keyName(int key) {
        if (key < 0) return "не назначен";
        String name = GLFW.glfwGetKeyName(key, 0);
        return name == null ? "KEY " + key : name.toUpperCase();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForBind && bindTarget != null) {
            ClientConfig.Module module = HuzClient.CONFIG.modules.get(bindTarget);
            module.bind = input.key() == GLFW.GLFW_KEY_ESCAPE ? -1 : input.key();
            waitingForBind = false;
            bindTarget = null;
            HuzClient.CONFIG.save();
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int w = 310;
        int h = configsPage ? 205 : selected == null ? 300 : selected.equals("Auto Minecart") ? 360 : 300;
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        context.fill(x, y, x + w, y + h, 0xEE151923);
        context.fill(x, y, x + w, y + 3, 0xFF8B5CF6);
        context.drawCenteredTextWithShadow(textRenderer, "HUZ CLIENT", width / 2, y + 12, 0xFFFFFFFF);
        String subtitle = configsPage ? "Профили" : selected != null ? selected : "PvP modules";
        context.drawCenteredTextWithShadow(textRenderer, subtitle, width / 2, y + 27, 0xFFBFA7FF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
