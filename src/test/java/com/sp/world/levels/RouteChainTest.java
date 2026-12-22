package com.sp.world.levels;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The route every player of a world shares: the first one through an exit decides where it leads.
 */
public class RouteChainTest {

    @Test
    @DisplayName("The first player through an exit records where it leads, later ones can not change it")
    void firstArrivalIsRecorded() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "poolrooms");
        chain.record("level0", "level1");
        assertEquals(Optional.of("poolrooms"), chain.next("level0"));
        assertTrue(chain.contains("poolrooms"));
        assertFalse(chain.contains("level1"));
    }

    @Test
    @DisplayName("The recorded route survives saving and loading")
    void survivesNbt() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "level2");
        chain.record("level2", "fun");
        NbtCompound nbt = new NbtCompound();
        chain.writeToNbt(nbt);
        assertEquals(List.of("level0", "level2", "fun"), RouteChain.readFromNbt(nbt).fromStart("level0"));
    }
}
