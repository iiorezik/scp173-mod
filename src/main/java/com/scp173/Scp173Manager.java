package com.scp173;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Моргание, случайное появление и преследование. */
public final class Scp173Manager {
    // Настройки (20 тиков = 1 секунда)
    private static final int FIRST_SPAWN_DELAY = 20 * 60;
    private static final int LOST_DELAY = 20 * 10;
    private static final int BLINK_MIN = 20 * 5;
    private static final int BLINK_MAX = 20 * 10;
    private static final int BLINK_LENGTH = 8;
    private static final double FAR = 48;

    private static final Map<UUID, Integer> nextBlink = new HashMap<>();
    private static final Map<UUID, Integer> blinkUntil = new HashMap<>();
    private static MinecraftServer lastServer;
    private static int lostTicks;

    public static boolean isBlinking(ServerPlayerEntity player) {
        return player.getServer().getTicks() < blinkUntil.getOrDefault(player.getUuid(), 0);
    }

    private static boolean isTarget(ServerPlayerEntity p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    public static ServerPlayerEntity nearestTarget(ServerWorld world, Vec3d from) {
        ServerPlayerEntity best = null;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (isTarget(p) && (best == null || p.squaredDistanceTo(from) < best.squaredDistanceTo(from))) best = p;
        }
        return best;
    }

    public static void tick(MinecraftServer server) {
        if (server != lastServer) { // открыли другой мир
            lastServer = server;
            nextBlink.clear();
            blinkUntil.clear();
            lostTicks = LOST_DELAY - FIRST_SPAWN_DELAY;
        }

        Scp173Entity scp = find(server);
        tickBlinks(server, scp);

        List<ServerPlayerEntity> targets = server.getPlayerManager().getPlayerList().stream()
                .filter(Scp173Manager::isTarget).toList();
        if (targets.isEmpty()) return;

        if (scp != null) {
            ServerWorld world = (ServerWorld) scp.getWorld();
            ServerPlayerEntity near = nearestTarget(world, scp.getPos());
            boolean close = near != null && near.squaredDistanceTo(scp) < FAR * FAR;
            if (close || Vision.anyoneSees(world, scp.getPos(), scp)) {
                lostTicks = 0;
                return;
            }
        }
        if (++lostTicks < LOST_DELAY) return;

        ServerPlayerEntity player = targets.get(server.getOverworld().random.nextInt(targets.size()));
        if (spawnNear(player, scp)) lostTicks = 0;
        else lostTicks = LOST_DELAY - 20; // не нашли места, повторим через секунду
    }

    private static Scp173Entity find(MinecraftServer server) {
        UUID uuid = Scp173State.get(server).current();
        if (uuid == null) return null;
        for (ServerWorld world : server.getWorlds()) {
            Entity e = world.getEntity(uuid);
            if (e instanceof Scp173Entity scp && scp.isAlive()) return scp;
        }
        return null;
    }

    private static void tickBlinks(MinecraftServer server, Scp173Entity scp) {
        int now = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            // Моргаем, только когда статуя рядом
            if (scp == null || !isTarget(p) || p.getWorld() != scp.getWorld() || p.squaredDistanceTo(scp) > 32 * 32) {
                nextBlink.remove(p.getUuid());
                continue;
            }
            int at = nextBlink.computeIfAbsent(p.getUuid(),
                    u -> now + p.getRandom().nextBetween(BLINK_MIN, BLINK_MAX));
            if (now >= at) {
                blinkUntil.put(p.getUuid(), now + BLINK_LENGTH);
                nextBlink.remove(p.getUuid());
                ServerPlayNetworking.send(p, new BlinkPayload(BLINK_LENGTH));
            }
        }
    }

    /** Ставит статую в 16-32 блоках от игрока там, где её никто не видит. */
    private static boolean spawnNear(ServerPlayerEntity player, Scp173Entity old) {
        ServerWorld world = player.getServerWorld();
        Random random = world.random;
        for (int attempt = 0; attempt < 30; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 16 + random.nextDouble() * 16;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;

            for (int y = player.getBlockY() + 8; y >= player.getBlockY() - 8; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) continue;
                Vec3d feet = Vec3d.ofBottomCenter(pos);
                Box box = Scp173Mod.SCP173.getDimensions().getBoxAt(feet);
                if (!world.isSpaceEmpty(box) || world.containsFluid(box)) continue;
                if (Vision.anyoneSees(world, feet, null)) continue;

                Scp173Entity fresh = Scp173Mod.SCP173.create(world, SpawnReason.EVENT);
                if (fresh == null) return false;
                fresh.refreshPositionAndAngles(feet.x, feet.y, feet.z, random.nextFloat() * 360, 0);
                if (!world.spawnEntity(fresh)) return false;
                Scp173State.get(world.getServer()).claim(fresh.getUuid());
                if (old != null) old.discard();
                return true;
            }
        }
        return false;
    }
}
