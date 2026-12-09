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

    private static final double SEARCH_RADIUS = 50.0;
    private static final double ATTACK_RANGE = 3.0;
    private static final int ATTACK_INTERVAL_TICKS = 16; // 0,8 s (20 ticków = 1 s)

    private static KeyBinding toggleKey;
    private static boolean enabled = false;
    private int ticksSinceAttack = ATTACK_INTERVAL_TICKS;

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

        // Na początku ticku, żeby klawisz W był ustawiony zanim gra przeliczy ruch gracza
        ClientTickEvents.START_CLIENT_TICK.register(this::holdForward);
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void holdForward(MinecraftClient client) {
        if (enabled && client.player != null && client.world != null
                && client.currentScreen == null) {
            client.options.forwardKey.setPressed(true);
        }
    }

    private void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            if (player != null) {
                player.sendMessage(Text.literal(enabled
                        ? "AutoWalker v3: WŁĄCZONY"
                        : "AutoWalker v3: WYŁĄCZONY"), true);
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

        ticksSinceAttack++;

        // Cały czas idź do przodu (jak przy trzymanym W)
        client.options.forwardKey.setPressed(true);
        // Skacz, gdy przed graczem jest przeszkoda
        client.options.jumpKey.setPressed(player.horizontalCollision);

        Optional<MobEntity> target = findTarget(client, player);
        if (target.isEmpty()) {
            return; // brak potwora: po prostu idź dalej przed siebie
        }

        MobEntity mob = target.get();
        // Obróć się w stronę potwora, żeby do niego iść
        lookAt(player, mob.getBoundingBox().getCenter());

        // Uderzaj co 0,8 s (16 ticków), gdy potwór jest w zasięgu
        if (player.distanceTo(mob) <= ATTACK_RANGE && ticksSinceAttack >= ATTACK_INTERVAL_TICKS) {
            client.interactionManager.attackEntity(player, mob);
            player.swingHand(Hand.MAIN_HAND);
            ticksSinceAttack = 0;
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
