package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The party room players arrive at before the real level.
 */
public class FunLobbyLayoutTest {

    private static Map<BlockPos, Piece> written() {
        Map<BlockPos, Piece> blocks = new HashMap<>();
        FunLobbyLayout.write(new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return true;
            }

            @Override
            public void set(int x, int y, int z, Piece piece) {
                blocks.put(new BlockPos(x, y, z), piece);
            }
        });
        return blocks;
    }

    @Test
    @DisplayName("Three slide entrances, one per color, on the same wall of the room")
    void threeSlides() {
        Map<SlideColor, BlockPos> entrances = FunLobbyLayout.slideEntrances();
        assertEquals(Set.of(SlideColor.values()), entrances.keySet());
        assertEquals(3, new HashSet<>(entrances.values()).size());
        int z = entrances.get(SlideColor.RED).getZ();
        for (BlockPos entrance : entrances.values()) {
            assertEquals(z, entrance.getZ(), "same wall");
            assertTrue(Math.abs(entrance.getX()) < FunLobbyLayout.SIZE / 2, "inside the width of the room: " + entrance);
        }
    }

    @Test
    @DisplayName("Party tables fill the room without blocking the slides")
    void tablesAwayFromSlides() {
        assertFalse(FunLobbyLayout.tables().isEmpty());
        for (BlockPos table : FunLobbyLayout.tables()) {
            for (BlockPos entrance : FunLobbyLayout.slideEntrances().values()) {
                assertTrue(table.getManhattanDistance(entrance) >= 4, table + " too close to " + entrance);
            }
            assertTrue(Math.abs(table.getX()) < FunLobbyLayout.SIZE / 2 && Math.abs(table.getZ()) < FunLobbyLayout.SIZE / 2);
        }
    }

    @Test
    @DisplayName("A bigger, taller room with a stage in the middle, curtains behind it")
    void stageInTheMiddle() {
        assertEquals(56, FunLobbyLayout.SIZE);
        assertEquals(10, FunLobbyLayout.HEIGHT);
        Map<BlockPos, Piece> blocks = written();
        BlockBox stage = FunLobbyLayout.stage();
        assertEquals(7, stage.getBlockCountX());
        assertEquals(7, stage.getBlockCountZ());
        for (int x = stage.getMinX(); x <= stage.getMaxX(); x++) {
            for (int z = stage.getMinZ(); z <= stage.getMaxZ(); z++) {
                assertNotEquals(FunLobbyLayout.AIR, blocks.getOrDefault(new BlockPos(x, FunLobbyLayout.FLOOR_Y + 1, z), FunLobbyLayout.AIR));
            }
        }
        assertEquals(new BlockPos(0, FunLobbyLayout.FLOOR_Y + 2, 0), FunLobbyLayout.center());
        assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(FunLobbyLayout.center(), FunLobbyLayout.AIR));
        assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(FunLobbyLayout.center().up(), FunLobbyLayout.AIR));
        for (int y = 1; y <= 4; y++) {
            assertNotEquals(FunLobbyLayout.AIR, blocks.getOrDefault(new BlockPos(0, FunLobbyLayout.FLOOR_Y + y, stage.getMinZ() - 1), FunLobbyLayout.AIR), "curtain");
        }
    }

    @Test
    @DisplayName("Long banquet tables, a ball pit and seven party spots, none in the way of the others")
    void furnished() {
        Map<BlockPos, Piece> blocks = written();
        assertTrue(FunLobbyLayout.tables().size() >= 40, "banquet tables");
        BlockBox pit = FunLobbyLayout.ballPit();
        assertTrue(pit.getBlockCountX() >= 6 && pit.getBlockCountZ() >= 6);
        assertFalse(pit.intersects(FunLobbyLayout.stage()));
        assertFalse(pit.contains(FunLobbyLayout.spawn()));
        for (BlockPos table : FunLobbyLayout.tables()) {
            assertFalse(pit.contains(table) || FunLobbyLayout.stage().expand(2).contains(table.withY(FunLobbyLayout.FLOOR_Y + 1)), "table in the way: " + table);
        }
        List<BlockPos> spots = FunLobbyLayout.partygoerSpots();
        assertEquals(7, spots.size());
        assertEquals(FunLobbyLayout.center(), spots.get(0));
        for (BlockPos spot : spots) {
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(spot, FunLobbyLayout.AIR), "spot " + spot);
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(spot.up(), FunLobbyLayout.AIR), "spot " + spot);
            assertTrue(spot.getManhattanDistance(FunLobbyLayout.spawn()) > 6, "too close to the spawn: " + spot);
        }
    }

    @Test
    @DisplayName("A tiled dance floor on dark carpet, candy striped columns, none in the way of a slide")
    void partyPlace() {
        Map<BlockPos, Piece> blocks = written();
        int floor = FunLobbyLayout.FLOOR_Y, north = -FunLobbyLayout.SIZE / 2;
        assertEquals(Piece.of("spb-revamped:fun_tile_white"), blocks.get(new BlockPos(0, floor, 0)));
        assertEquals(Piece.of("spb-revamped:fun_tile_yellow"), blocks.get(new BlockPos(1, floor, 0)));
        assertEquals(Piece.of("spb-revamped:fun_tile_blue"), blocks.get(new BlockPos(0, floor, 1)));
        assertEquals(Piece.of("spb-revamped:fun_carpet"), blocks.get(new BlockPos(20, floor, 20)));
        assertEquals("spb-revamped:party_pillar", blocks.get(new BlockPos(8, floor + 9, north)).id(), "column between two slides");
        for (int x = -3; x <= 3; x++) {
            for (int y = 3; y <= 5; y++) {
                Piece at = blocks.getOrDefault(new BlockPos(x, floor + y, north), FunLobbyLayout.AIR);
                assertTrue(at.equals(FunLobbyLayout.AIR) || Math.abs(x) > 1, "in the way of the blue slide: " + at + " at " + x + ", " + y);
            }
        }
    }

    @Test
    @DisplayName("Every pillar and curtain has a foot and a head, and every table is joined to its neighbours only")
    void piecesFitTogether() {
        Map<BlockPos, Piece> blocks = written();
        for (Map.Entry<BlockPos, Piece> e : blocks.entrySet()) {
            Piece piece = e.getValue(), above = blocks.get(e.getKey().up()), below = blocks.get(e.getKey().down());
            if (piece.id().endsWith("party_pillar") || piece.id().endsWith("party_curtain")) {
                boolean on = below != null && below.id().equals(piece.id()), under = above != null && above.id().equals(piece.id());
                String part = !on ? "bottom" : !under ? "top" : "middle";
                assertTrue(piece.properties().contains("part=" + part), piece + " at " + e.getKey());
            } else if (piece.id().endsWith("party_table")) {
                for (int side = -1; side <= 1; side += 2) {
                    Piece next = blocks.get(e.getKey().south(side));
                    boolean joined = next != null && next.id().equals(piece.id());
                    assertTrue(piece.properties().contains((side < 0 ? "north=" : "south=") + joined), piece + " at " + e.getKey());
                }
            }
        }
    }

    @Test
    @DisplayName("Walls have a wainscot along the floor and a frieze under the ceiling")
    void wainscot() {
        Map<BlockPos, Piece> blocks = written();
        BlockPos wall = new BlockPos(FunLobbyLayout.SIZE / 2, FunLobbyLayout.FLOOR_Y + 1, 5);
        assertEquals(Piece.of("spb-revamped:fun_wainscot"), blocks.get(wall));
        assertEquals(Piece.of("spb-revamped:fun_wallpaper"), blocks.get(wall.up(3)));
        assertEquals(Piece.of("spb-revamped:fun_frieze"), blocks.get(wall.up(FunLobbyLayout.HEIGHT - 1)));
        assertTrue(blocks.containsValue(Piece.of("spb-revamped:fun_smile")), "a smile somewhere");
    }

    @Test
    @DisplayName("Each slide is a plastic panel with steps up to a dark round mouth and a tunnel behind")
    void entranceLooksLikeASlide() {
        Map<BlockPos, Piece> blocks = written();
        for (Map.Entry<SlideColor, BlockPos> e : FunLobbyLayout.slideEntrances().entrySet()) {
            BlockPos mouth = e.getValue();
            assertEquals(FunLobbyLayout.FLOOR_Y + 3, mouth.getY());
            assertNotEquals(FunLobbyLayout.AIR, blocks.getOrDefault(mouth.add(0, -1, 1), FunLobbyLayout.AIR), "platform");
            assertNotEquals(FunLobbyLayout.AIR, blocks.getOrDefault(mouth.add(0, -2, 2), FunLobbyLayout.AIR), "step");
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(mouth.add(0, -1, 2), FunLobbyLayout.AIR), "room to step onto the step");
            // Jumping is off in the Backrooms: every rise up to the mouth is a stair, never a full block
            Piece stair = FunLobbyLayout.stairs(e.getKey(), "north", "bottom");
            assertEquals(stair, blocks.get(mouth.add(0, -2, 2)), "first step");
            assertEquals(stair, blocks.get(mouth.add(0, -1, 1)), "second step");
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(mouth.add(0, 0, 1), FunLobbyLayout.AIR), "room on the top step");
            assertEquals(FunLobbyLayout.chutePiece(e.getKey()), blocks.get(mouth.add(0, 0, -3)), "chute in the tunnel");
            assertEquals(FunLobbyLayout.plastic(e.getKey()), blocks.get(mouth.add(2, 1, 0)), "panel");
            // The mouth is round: one ring block in the middle of the opening, and nothing square around it
            BlockPos ring = mouth.up();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    assertEquals(dx == 0 && dy == 0 ? FunLobbyLayout.mouthPiece(e.getKey()) : FunLobbyLayout.AIR,
                            blocks.getOrDefault(ring.add(dx, dy, 0), FunLobbyLayout.AIR), "opening at " + dx + ", " + dy);
                }
            }
            for (Vec3d p : SlidePath.entry(e.getKey())) {
                BlockPos at = BlockPos.ofFloored(p);
                assertTrue(FunLobbyLayout.contains(at));
                // The ride goes through the ring, which has nothing to bump into
                if (at.equals(ring)) continue;
                assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(at, FunLobbyLayout.AIR), "tunnel at " + at);
                assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(at.up(), FunLobbyLayout.AIR), "tunnel at " + at.up());
            }
            assertNotEquals(FunLobbyLayout.LIGHT, blocks.get(mouth.north(5).up(3)), "the tunnel is dark");
        }
    }

    @Test
    @DisplayName("Rebuilding the lobby in an old world stays inside its box")
    void lobbyInItsBox() {
        BlockBox box = FunLobbyLayout.box();
        List<BlockPos> outside = new ArrayList<>();
        FunLobbyLayout.write(new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return true;
            }

            @Override
            public void set(int x, int y, int z, Piece piece) {
                if (!box.contains(x, y, z)) outside.add(new BlockPos(x, y, z));
            }
        });
        assertTrue(outside.isEmpty(), "outside the box: " + outside);
    }

    @Test
    @DisplayName("You arrive standing on the floor of an open room, and every slide entrance can be walked into")
    void walkable() {
        Map<BlockPos, Piece> blocks = written();
        BlockPos spawn = FunLobbyLayout.spawn();
        assertNotEquals(FunLobbyLayout.AIR, blocks.getOrDefault(spawn.down(), FunLobbyLayout.AIR), "floor under the spawn");
        for (int y = 0; y < FunLobbyLayout.HEIGHT - 1; y++) {
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(spawn.up(y), FunLobbyLayout.AIR), "room above the spawn at " + y);
        }
        for (Map.Entry<SlideColor, BlockPos> e : FunLobbyLayout.slideEntrances().entrySet()) {
            BlockPos entrance = e.getValue();
            assertEquals(FunLobbyLayout.AIR, blocks.getOrDefault(entrance, FunLobbyLayout.AIR), "entrance " + entrance);
            // At head height is the ring of the round mouth, which has nothing to bump into
            assertEquals(FunLobbyLayout.mouthPiece(e.getKey()), blocks.get(entrance.up()), "entrance " + entrance);
        }
    }
}
