package com.example.spearlunge;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.HitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpearLungeClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("spearlunge");

    private SpearLungeConfig config;

    /** Slot the player was on before we switched; -1 when nothing is pending. */
    private int originalSlot = -1;
    /** Slot we switched to (the spear). */
    private int spearSlot = -1;
    private int cooldown = 0;
    private boolean attackWasDown = false;

    @Override
    public void onInitializeClient() {
        config = SpearLungeConfig.load();

        ClientTickEvents.START_CLIENT_TICK.register(this::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    }

    private void onStartTick(MinecraftClient client) {
        if (cooldown > 0) cooldown--;

        boolean down = client.options.attackKey.isPressed();
        boolean justPressed = down && !attackWasDown; // rising edge only: holding the button never re-triggers
        attackWasDown = down;

        if (!justPressed || originalSlot != -1) return;
        if (!config.enabled || cooldown > 0) return;

        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) return;
        if (client.currentScreen != null || player.isSpectator() || player.isUsingItem()) return;

        PlayerInventory inventory = player.getInventory();
        int current = inventory.getSelectedSlot();

        // Already holding a spear: vanilla handles it, nothing to do.
        if (isSpear(inventory.getStack(current))) return;

        if (config.skipWhenTargetingBlocks
                && client.crosshairTarget != null
                && client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            return;
        }

        int slot = findHotbarSpear(inventory);
        if (slot < 0) return; // no valid spear in hotbar -> do nothing

        // Switch now. Vanilla's attack handling later in this same tick will use the spear
        // and sync the selected slot to the server.
        originalSlot = current;
        spearSlot = slot;
        inventory.setSelectedSlot(slot);
        cooldown = config.cooldownTicks;
    }

    private void onEndTick(MinecraftClient client) {
        if (originalSlot == -1) return;

        ClientPlayerEntity player = client.player;
        if (player != null) {
            PlayerInventory inventory = player.getInventory();
            // Only restore if the player didn't change slots themselves in the meantime.
            if (inventory.getSelectedSlot() == spearSlot) {
                inventory.setSelectedSlot(originalSlot);
            }
        }
        originalSlot = -1;
        spearSlot = -1;
    }

    private void reset() {
        originalSlot = -1;
        spearSlot = -1;
        cooldown = 0;
        attackWasDown = false;
    }

    private static int findHotbarSpear(PlayerInventory inventory) {
        for (int i = 0; i < 9; i++) {
            if (isSpear(inventory.getStack(i))) return i;
        }
        return -1;
    }

    private static boolean isSpear(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return Registries.ITEM.getId(stack.getItem()).getPath().endsWith("_spear");
    }
          }
