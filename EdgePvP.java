package edgepvp;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

public class EdgePvP implements ClientModInitializer {
    private boolean showHud = true;
    private boolean toggleSprint = true;
    private final Clicks left = new Clicks();
    private final Clicks right = new Clicks();

    @Override
    public void onInitializeClient() {
        KeyBinding hudKey = register("Toggle HUD", GLFW.GLFW_KEY_RIGHT_SHIFT);
        KeyBinding sprintKey = register("Toggle Sprint", GLFW.GLFW_KEY_V);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (hudKey.wasPressed()) showHud = !showHud;
            while (sprintKey.wasPressed()) {
                toggleSprint = !toggleSprint;
                if (!toggleSprint) client.options.sprintKey.setPressed(false);
            }
            if (toggleSprint && client.player != null) client.options.sprintKey.setPressed(true);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private static KeyBinding register(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, key, "EdgePvP"));
    }

    private void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        GameOptions o = mc.options;
        left.update(o.attackKey.isPressed());
        right.update(o.useKey.isPressed());
        if (!showHud || o.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;

        int y = 4;
        y = line(context, "FPS: " + mc.getCurrentFps(), 4, y);
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        y = line(context, "Ping: " + (entry == null ? 0 : entry.getLatency()) + " ms", 4, y);
        y = line(context, String.format("XYZ: %d %d %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()), 4, y);
        y = line(context, "Sprint: " + (toggleSprint ? "ON" : "OFF"), 4, y);

        y += 4;
        key(context, "W", 26, y, 20, o.forwardKey.isPressed());
        y += 22;
        key(context, "A", 4, y, 20, o.leftKey.isPressed());
        key(context, "S", 26, y, 20, o.backKey.isPressed());
        key(context, "D", 48, y, 20, o.rightKey.isPressed());
        y += 22;
        key(context, "L " + left.count(), 4, y, 31, o.attackKey.isPressed());
        key(context, "R " + right.count(), 37, y, 31, o.useKey.isPressed());
        y += 22;
        key(context, "SPACE", 4, y, 64, o.jumpKey.isPressed());
        y += 24;

        for (StatusEffectInstance effect : mc.player.getStatusEffects()) {
            String time = effect.isInfinite() ? "--"
                    : String.format("%d:%02d", effect.getDuration() / 1200, effect.getDuration() / 20 % 60);
            String name = effect.getEffectType().value().getName().getString();
            y = line(context, name + " " + (effect.getAmplifier() + 1) + "  " + time, 4, y);
        }

        int armorY = context.getScaledWindowHeight() - 80;
        for (int i = 3; i >= 0; i--) {
            ItemStack stack = mc.player.getInventory().armor.get(i);
            if (stack.isEmpty()) continue;
            int x = context.getScaledWindowWidth() - 50;
            context.drawItem(stack, x, armorY);
            if (stack.isDamageable()) {
                int percent = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                line(context, percent + "%", x + 20, armorY + 4);
            }
            armorY += 18;
        }
    }

    private static int line(DrawContext context, String text, int x, int y) {
        context.drawText(MinecraftClient.getInstance().textRenderer, text, x, y, 0xFFFFFFFF, true);
        return y + 11;
    }

    private static void key(DrawContext context, String label, int x, int y, int width, boolean down) {
        var font = MinecraftClient.getInstance().textRenderer;
        context.fill(x, y, x + width, y + 20, down ? 0xCCFFFFFF : 0x80000000);
        context.drawText(font, label, x + (width - font.getWidth(label)) / 2, y + 6,
                down ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    private static class Clicks {
        private final ArrayDeque<Long> times = new ArrayDeque<>();
        private boolean wasDown;

        void update(boolean down) {
            long now = System.currentTimeMillis();
            if (down && !wasDown) times.add(now);
            wasDown = down;
            while (!times.isEmpty() && now - times.peek() > 1000) times.poll();
        }

        int count() { return times.size(); }
    }
}
