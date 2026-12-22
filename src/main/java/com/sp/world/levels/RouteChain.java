package com.sp.world.levels;

import net.minecraft.nbt.NbtCompound;

import java.util.*;

/**
 * The route every player of a world shares, as level ids: once the first player leaves a level, where they went is
 * where everyone leaving that level goes. Kept in the overworld's {@link com.sp.cca_stuff.WorldEvents}.
 */
public class RouteChain {
    private final Map<String, String> next = new LinkedHashMap<>();

    public Optional<String> next(String fromLevelId) {
        return Optional.ofNullable(this.next.get(fromLevelId));
    }

    /**
     * Records where {@code fromLevelId} leads. Does nothing if it already leads somewhere.
     */
    public void record(String fromLevelId, String toLevelId) {
        this.next.putIfAbsent(fromLevelId, toLevelId);
    }

    public boolean contains(String levelId) {
        return this.next.containsKey(levelId) || this.next.containsValue(levelId);
    }

    /**
     * The levels of the route in order, starting at {@code startLevelId}.
     */
    public List<String> fromStart(String startLevelId) {
        List<String> levels = new ArrayList<>();
        String level = startLevelId;
        while (level != null && !levels.contains(level)) {
            levels.add(level);
            level = this.next.get(level);
        }
        return levels;
    }

    public void writeToNbt(NbtCompound nbt) {
        NbtCompound tag = new NbtCompound();
        this.next.forEach(tag::putString);
        nbt.put("routeChain", tag);
    }

    public static RouteChain readFromNbt(NbtCompound nbt) {
        RouteChain chain = new RouteChain();
        NbtCompound tag = nbt.getCompound("routeChain");
        for (String key : tag.getKeys()) {
            chain.next.put(key, tag.getString(key));
        }
        return chain;
    }
}
