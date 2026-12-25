package ru.easymine;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class EasyMineClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static KeyBinding nextModeKey;

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("easymine", "controls"));

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easymine.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                CATEGORY
        ));

        nextModeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easymine.next_mode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                EasyMineConfig.enabled = !EasyMineConfig.enabled;
                EasyMineConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.translatable(
                            EasyMineConfig.enabled
                                    ? "message.easymine.enabled"
                                    : "message.easymine.disabled"
                    ), true);
                }
            }

            while (nextModeKey.wasPressed()) {
                EasyMineConfig.mode = EasyMineConfig.mode.next();
                EasyMineConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.translatable(
                                    "message.easymine.mode",
                                    Text.translatable("mode.easymine." +
                                            EasyMineConfig.mode.name().toLowerCase())
                            ),
                            true
                    );
                }
            }
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!world.isClient() || hand != Hand.MAIN_HAND || !EasyMineConfig.enabled) {
                return ActionResult.PASS;
            }

            MinecraftClient client = MinecraftClient.getInstance();

            if (!ClientPlayNetworking.canSend(MineRequestPayload.ID)) {
                player.sendMessage(Text.translatable("message.easymine.server_required"), true);
                return ActionResult.PASS;
            }

            EasyMineConfig.clamp();
            ClientPlayNetworking.send(new MineRequestPayload(
                    pos.toImmutable(),
                    EasyMineConfig.mode.ordinal(),
                    EasyMineConfig.width,
                    EasyMineConfig.height
            ));

            player.swingHand(Hand.MAIN_HAND);
            return ActionResult.FAIL;
        });
    }
}
