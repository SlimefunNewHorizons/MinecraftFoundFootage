package com.sp.world.fun;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Whose eyes a caught player watches the rest of the round through.
 */
public final class FunSpectate {
    private FunSpectate() {}

    /**
     * Keeps {@code current} while they are alive, else the next player alive after it (by id, going round), never
     * {@code dead} itself.
     */
    public static Optional<UUID> pickTarget(List<UUID> alive, UUID dead, @Nullable UUID current) {
        List<UUID> others = alive.stream().filter(uuid -> !uuid.equals(dead)).sorted().toList();
        if (others.isEmpty()) return Optional.empty();
        if (current == null) return Optional.of(others.get(0));
        if (others.contains(current)) return Optional.of(current);
        return Optional.of(others.stream().filter(uuid -> uuid.compareTo(current) > 0).findFirst().orElse(others.get(0)));
    }
}
