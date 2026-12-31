package com.mlh.aero_player_tilt.tilt;

import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class DeckCarryGrace {
    private DeckCarryGrace() {}

    private static int carryTicks() {
        return (int) Math.round(
                com.mlh.aero_player_tilt.client.config.Config.value(
                        com.mlh.aero_player_tilt.client.config.Config.DECK_CARRY_TICKS, 20.0));
    }

    private record Footing(UUID deck, int tick) {}

    private static final class Table {
        final Map<Entity, Integer> supported = Collections.synchronizedMap(new WeakHashMap<>());
        final Map<Entity, Footing> footed = Collections.synchronizedMap(new WeakHashMap<>());
    }

    private static final Table CLIENT = new Table();
    private static final Table SERVER = new Table();

    private static Table tableFor(Entity entity) {
        return entity.level().isClientSide ? CLIENT : SERVER;
    }

    public static void supported(Entity entity) {
        tableFor(entity).supported.put(entity, entity.tickCount);
    }

    public static void touched(Entity entity) {
        tableFor(entity).supported.putIfAbsent(entity, entity.tickCount);
    }

    public static void separated(Entity entity) {
        tableFor(entity).supported.remove(entity);
    }

    public static boolean supportedWithin(Entity entity, int ticks) {
        Integer last = tableFor(entity).supported.get(entity);
        if (last == null) return false;

        int age = entity.tickCount - last;
        return age >= 0 && age <= ticks;
    }

    private static final int FOOTING_TICKS = 2;

    public static void footing(Entity entity, @Nullable UUID deckId) {
        if (deckId == null) {
            tableFor(entity).footed.remove(entity);
            return;
        }

        tableFor(entity).footed.put(entity, new Footing(deckId, entity.tickCount));
    }

    public static boolean footedOn(Entity entity, UUID deckId) {
        Footing footing = tableFor(entity).footed.get(entity);
        if (footing == null || !footing.deck().equals(deckId)) return false;

        int age = entity.tickCount - footing.tick();
        return age >= 0 && age <= FOOTING_TICKS;
    }

    public static boolean supportedRecently(Entity entity) {
        Integer last = tableFor(entity).supported.get(entity);
        if (last == null) return false;

        int age = entity.tickCount - last;
        return age >= 0 && age <= carryTicks();
    }
}
