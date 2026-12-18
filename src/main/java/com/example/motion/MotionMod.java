package com.example.motion;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class MotionMod implements ClientModInitializer {
    static boolean enabled = false;
    static int slot = 0;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("plugiins").executes(c -> {
                enabled = true;
                c.getSource().sendFeedback(Text.literal("Motion AÇIK (slot " + (slot + 1) + ")"));
                return 1;
            }));
            dispatcher.register(ClientCommandManager.literal("scripts").executes(c -> {
                enabled = false;
                c.getSource().sendFeedback(Text.literal("Motion KAPALI"));
                return 1;
            }));
            dispatcher.register(ClientCommandManager.literal("motion")
                .then(ClientCommandManager.argument("slot", IntegerArgumentType.integer(1, 9))
                    .executes(c -> {
                        int n = IntegerArgumentType.getInteger(c, "slot");
                        slot = n - 1;
                        c.getSource().sendFeedback(Text.literal("Motion slot: " + n));
                        return 1;
                    })));
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient || !enabled) return ActionResult.PASS;
            int cur = player.getInventory().selectedSlot;
            if (slot == cur) return ActionResult.PASS;

            boolean crit = player.fallDistance > 0.0F
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle()
                && !player.isSprinting()
                && player.getAttackCooldownProgress(0.5F) > 0.9F;
            if (crit) return ActionResult.PASS;

            ClientPlayNetworkHandler nh = MinecraftClient.getInstance().getNetworkHandler();
            if (nh == null) return ActionResult.PASS;

            nh.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            nh.sendPacket(PlayerInteractEntityC2SPacket.attack(entity, player.isSneaking()));
            nh.sendPacket(new UpdateSelectedSlotC2SPacket(cur));
            player.swingHand(Hand.MAIN_HAND);
            return ActionResult.FAIL;
        });
    }
}
