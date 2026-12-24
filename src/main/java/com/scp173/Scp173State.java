package com.scp173;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.UUID;

/** Запоминает в сохранении мира, какой SCP-173 настоящий. */
public class Scp173State extends PersistentState {
    private UUID current;

    private static final Type<Scp173State> TYPE =
            new Type<>(Scp173State::new, Scp173State::fromNbt, null);

    public static Scp173State get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "scp173");
    }

    private static Scp173State fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        Scp173State state = new Scp173State();
        if (nbt.containsUuid("Current")) state.current = nbt.getUuid("Current");
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        if (current != null) nbt.putUuid("Current", current);
        return nbt;
    }

    public UUID current() {
        return current;
    }

    public void claim(UUID uuid) {
        current = uuid;
        markDirty();
    }
}
