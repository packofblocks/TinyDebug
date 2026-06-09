package com.packofblocks.tinydebug;

import com.mojang.blaze3d.platform.InputConstants;
import com.packofblocks.tinydebug.config.TinyDebugConfig;
import com.packofblocks.tinydebug.render.TinyDebugHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class TinyDebugClient implements ClientModInitializer {
    public static final String MOD_ID = "tinydebug";

    public static TinyDebugConfig CONFIG;

    private static KeyMapping toggleOverlayKey;
    private static KeyMapping cyclePresetKey;
    private static KeyMapping copyCoordinatesKey;
    private static KeyMapping holdExpandedKey;

    private static boolean capturedDeathThisLife = false;

    @Override
    public void onInitializeClient() {
        CONFIG = TinyDebugConfig.load();

        registerKeyMappings();
        registerHud();
        registerTickHandler();
    }

    public static boolean isExpandedHeld() {
        return holdExpandedKey != null && holdExpandedKey.isDown();
    }

    private static void registerKeyMappings() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );

        toggleOverlayKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tinydebug.toggle_overlay",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                category
        ));

        cyclePresetKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tinydebug.cycle_preset",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F9,
                category
        ));

        copyCoordinatesKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tinydebug.copy_coordinates",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F10,
                category
        ));

        holdExpandedKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tinydebug.hold_expanded",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F7,
                category
        ));
    }

    private static void registerHud() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "overlay"),
                TinyDebugHud::render
        );
    }

    private static void registerTickHandler() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleKeyMappings(client);
            rememberDeathPosition(client);
        });
    }

    private static void handleKeyMappings(Minecraft client) {
        while (toggleOverlayKey.consumeClick()) {
            CONFIG.enabled = !CONFIG.enabled;
            CONFIG.save();
            sendTinyDebugMessage(client, CONFIG.enabled ? "Overlay enabled" : "Overlay disabled");
        }

        while (cyclePresetKey.consumeClick()) {
            CONFIG.cyclePreset();
            CONFIG.save();
            sendTinyDebugMessage(client, "Preset: " + CONFIG.presetName);
        }

        while (copyCoordinatesKey.consumeClick()) {
            copyCoordinates(client);
        }
    }

    private static void rememberDeathPosition(Minecraft client) {
        if (client.player == null) {
            capturedDeathThisLife = false;
            return;
        }

        if (client.player.isDeadOrDying() || client.player.getHealth() <= 0.0F) {
            if (!capturedDeathThisLife) {
                BlockPos pos = client.player.blockPosition();
                CONFIG.lastDeathX = pos.getX();
                CONFIG.lastDeathY = pos.getY();
                CONFIG.lastDeathZ = pos.getZ();
                CONFIG.hasLastDeath = true;
                CONFIG.save();
                capturedDeathThisLife = true;
            }
        } else {
            capturedDeathThisLife = false;
        }
    }

    private static void copyCoordinates(Minecraft client) {
        if (client.player == null) {
            return;
        }

        BlockPos pos = client.player.blockPosition();
        String text = switch (CONFIG.copyFormat) {
            case "tp" -> "/tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
            case "commas" -> pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            default -> pos.getX() + " " + pos.getY() + " " + pos.getZ();
        };

        client.keyboardHandler.setClipboard(text);
        sendTinyDebugMessage(client, "Copied coordinates: " + text);
    }

    public static void sendTinyDebugMessage(Minecraft client, String message) {
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("[TinyDebug] " + message));
        }
    }
}
