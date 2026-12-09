package com.example.autowalker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.Optional;

/**
 * Lewy Alt włącza/wyłącza tryb: gracz sam idzie do przodu,
 * skręca w stronę najbliższego potwora i go atakuje.
 */
public class AutoWalkerClient implements ClientModInitializer {

    private static final double SEARCH_RADIUS = 16.0;
    private static final double ATTACK_RANGE = 3.0;

    private static KeyBinding toggleKey;
    private static boolean enabled = false;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of("autowalker", "main"));

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autowalker.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_ALT,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            if (player != null) {
                player.sendMessage(Text.literal(enabled
                        ? "AutoWalker: WŁĄCZONY"
                        : "AutoWalker: WYŁĄCZONY"), true);
            }
            if (!enabled) {
                releaseKeys(client);
            }
        }

        if (!enabled) return;

        // Wyłącz przy wyjściu ze świata lub otwartym ekranie (menu, czat, ekwipunek)
        if (player == null || client.world == null) {
            enabled = false;
            return;
        }
        if (client.currentScreen != null) {
            releaseKeys(client);
            return;
        }
        // Wyłącz, gdy gracz umrze
        if (!player.isAlive()) {
            enabled = false;
            releaseKeys(client);
            return;
        }

        Optional<MobEntity> target = findTarget(client, player);

        // Zawsze idź do przodu
        client.options.forwardKey.setPressed(true);
        // Skacz, gdy przed graczem jest przeszkoda
        client.options.jumpKey.setPressed(player.horizontalCollision);

        if (target.isPresent()) {
            MobEntity mob = target.get();
            lookAt(player, mob.getBoundingBox().getCenter());

            if (player.distanceTo(mob) <= ATTACK_RANGE
                    && player.getAttackCooldownProgress(0.5f) >= 1.0f) {
                client.interactionManager.attackEntity(player, mob);
                player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private Optional<MobEntity> findTarget(MinecraftClient client, ClientPlayerEntity player) {
        Box box = player.getBoundingBox().expand(SEARCH_RADIUS);
        return client.world.getEntitiesByClass(MobEntity.class, box, e ->
                        e.isAlive()
                                && e instanceof Monster
                                && !(e instanceof EndermanEntity)          // wzrok Endermana = agresja
                                && !(e instanceof ZombifiedPiglinEntity)   // atakuje całą grupą
                                && player.canSee(e))
                .stream()
                .min(Comparator.comparingDouble(player::squaredDistanceTo));
    }

    private void lookAt(ClientPlayerEntity player, Vec3d target) {
        Vec3d eyes = player.getEyePos();
        double dx = target.x - eyes.x;
        double dy = target.y - eyes.y;
        double dz = target.z - eyes.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        player.setYaw(yaw);
        player.setPitch(pitch);
    }

    private void releaseKeys(MinecraftClient client) {
        client.options.forwardKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
    }
}
