package com.sp.init;

import com.sp.SPBRevamped;
import com.sp.block.SprintBlockSoundGroup;
import com.sp.block.custom.*;
import com.sp.block.custom.fun.*;
import com.sp.block.custom.pipes.*;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.GlassBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.shape.VoxelShapes;

public class ModBlocks {

    public static final Block VOID_BLOCK = registerBlock("void_block",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    //////Level 1 Stuff//////
    public static final Block WALL_BLOCK = registerBlock("wall_block",
            new WallBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.WALL)));

    public static final Block WALL_BLOCK_2 = registerBlock("wall_block_2",
            new WallBlock(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.WALL)));


    public static final Block CARPET_BLOCK = registerBlock("carpet_block",
            new CarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.CARPET)));

    public static final Block CEILING_TILE = registerBlock("ceiling_tile",
            new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.CEILING_TILE)));

    public static final Block GHOST_CEILING_TILE = registerBlock("ghost_ceiling_tile",
            new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).solid().noBlockBreakParticles().collidable(false)));


    public static final Block FLUORESCENT_LIGHT = registerBlock("fluorescent_light",
            new FluorescentLightBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles()));


    public static final Block WALL_ARROW_1 = registerBlock("arrow1",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_ARROW_2 = registerBlock("arrow2",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_ARROW_3 = registerBlock("arrow3",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_ARROW_4 = registerBlock("arrow4",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));


    public static final Block WALL_SMALL_1 = registerBlock("wall_small_1",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_SMALL_2 = registerBlock("wall_small_2",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_DRAWING_DOOR = registerBlock("wall_drawing_door",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_DRAWING_WINDOW = registerBlock("wall_drawing_window",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block drawingMarker = registerBlock("drawing_marker",
            new DrawingMarker(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles()));


    public static final Block RUG_1 = registerBlock("rug1",
            new Rug(FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block RUG_2 = registerBlock("rug2",
            new Rug(FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block CHAINFENCE = registerBlock("chain_fence",
            new ChainFence(FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).hardness(-1f).noBlockBreakParticles()));

    public static final Block NEWSTAIRS = registerBlock("new_stairs",
            new NewStairs(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block BRICKS = registerBlock("bricks",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles()));



    //////Level 2 and 3 Stuff//////
    public static final Block THIN_FLUORESCENT_LIGHT = registerBlock("thin_fluorescent_light",
            new ThinFluorescentLightBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles()));

    public static final Block EMERGENCY_LIGHT = registerBlock("emergency_light",
            new EmergencyLightBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles()));

    public static final Block BOTTOM_TRIM = registerBlock("bottom_trim",
            new BottomTrim(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).collidable(false).nonOpaque().noBlockBreakParticles().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block CONCRETE_BLOCK_1 = registerBlock("concrete1",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_2 = registerBlock("concrete2",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_5 = registerBlock("concrete5",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_6 = registerBlock("concrete6",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block CONCRETE_BLOCK_7 = registerBlock("concrete7",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_9 = registerBlock("concrete9",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_9_SLAB = registerBlock("concrete9slab",
            new SlabBlock(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_10 = registerBlock("concrete10",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_11 = registerBlock("concrete11",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block CONCRETE_BLOCK_12 = registerBlock("concrete12",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));


    public static final Block THIN_PIPE = registerBlock("thin_pipe",
            new ThinPipe(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block THIN_PIPE_CORNER = registerBlock("thin_pipe_corner",
            new ThinPipeCorner(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block PIPE = registerBlock("pipe",
            new Pipe(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block PIPE_MIDDLE = registerBlock("pipe_middle",
            new Pipe(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block PIPE_CORNER = registerBlock("pipe_corner",
            new PipeCorner(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block BIG_PIPE = registerBlock("big_pipe",
            new Pipe(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block BIG_PIPE_MIDDLE = registerBlock("big_pipe_middle",
            new Pipe(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block SMALL_PIPE_SET = registerBlock("small_pipe_set",
            new SmallPipeSet(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));


    public static final Block WALL_TEXT_1 = registerBlock("wall_text_1",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_2 = registerBlock("wall_text_2",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_3 = registerBlock("wall_text_3",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_4 = registerBlock("wall_text_4",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_5 = registerBlock("wall_text_5",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_6 = registerBlock("wall_text_6",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_7 = registerBlock("wall_text_7",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_8 = registerBlock("wall_text_8",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block WALL_TEXT_99 = registerBlock("wall_text_99",
            new WallText(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().collidable(false).sounds(SprintBlockSoundGroup.SILENT)));


    public static final Block WOODEN_CRATE = registerBlock("wooden_crate",
            new WoodenCrate(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).solid().noBlockBreakParticles()));



    //////Poolrooms Stuff//////
    public static final Block POOLROOMS_SKY_BLOCK = registerBlock("pool_sky",
            new GlassBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.SILENT)));

    public static final Block POOL_TILES = registerBlock("pool_tiles",
            new Block(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block POOL_TILE_WALL = registerBlock("pool_tile_wall",
            new PoolTileWall(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).solid().noBlockBreakParticles()));

    public static final Block POOL_TILE_SLOPE = registerBlock("slope",
            new PoolTileSlopeBlock(FabricBlockSettings.copyOf(Blocks.STONE).hardness(-1f).noBlockBreakParticles().nonOpaque().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block CEILINGLIGHT = registerBlock("ceiling_light",
            new CeilingLight(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles()));


    ///////Infinite Fields Stuff//////
    public static final Block POWER_POLE_TOP = registerBlock("power_pole_top",
            new UtilityPole(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).noBlockBreakParticles(), 5));

    public static final Block POWER_POLE = registerBlock("power_pole",
            new UtilityPole(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).noBlockBreakParticles(), 5));

    public static final Block DIRT = registerBlock("dirt",
            new Block(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.GRASS2)));


    ///////Level 324 Stuff//////
    public static final Block ROAD = registerBlock("road",
            new Block(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_11).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block RED_DIRT = registerBlock("red_dirt",
            new Block(FabricBlockSettings.copyOf(Blocks.GRASS_BLOCK).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.GRASS2)));

    public static final Block PLASTIC = registerBlock("plastic",
            new Block(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.SHROOMLIGHT)));

    public static final Block NONE_REFLECTIVE_PLASTIC = registerBlock("none_reflective_plastic",
            new Block(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.SHROOMLIGHT)));

    public static final Block RED_METAL_CASING = registerBlock("red_metal_casing",
            new RedMetalCasingBlock(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.METAL)));

    public static final Block PILLAR = registerBlock("pillar",
            new PillarBlock(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.SHROOMLIGHT)));

    public static final Block POLE = registerBlock("pole",
            new UtilityPole(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.SHROOMLIGHT), 6));

    public static final Block LAMP = registerBlock("lamp",
            new LampBlock(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_9).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.METAL)));

    public static final Block WINDOW = registerBlock("window",
            new WindowBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.GLASS)));

    public static final Block TINY_FLUORESCENT_LIGHT = registerBlock("tiny_fluorescent_light",
            new TinyFluorescentLightBlock(FabricBlockSettings.copyOf(Blocks.GLASS).hardness(-1f).noBlockBreakParticles()));

    public static final Block FLOOR_TILING = registerBlock("floor_tiling",
            new Block(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_11).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block DOUBLE_SIDED_SHELF = registerBlock("double_sided_shelf",
            new DoubleSidedShelfBlock(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_11).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    public static final Block ONE_SIDED_SHELF = registerBlock("one_sided_shelf",
            new DoubleSidedShelfBlock(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_11).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.WOOD)));

    public static final Block PAVEMENT = registerBlock("pavement",
            new Block(FabricBlockSettings.copyOf(ModBlocks.CONCRETE_BLOCK_11).hardness(-1f).noBlockBreakParticles().sounds(SprintBlockSoundGroup.CONCRETE)));

    ///////Level 94 Stuff//////
    public static final Block SIGN_POLE = registerBlock("sign_pole",
            new SignPoleBlock(FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).hardness(-1f).nonOpaque().noBlockBreakParticles().sounds(SprintBlockSoundGroup.METAL)));

    public static final Block STOP_SIGN = registerBlock("stop_sign",
            new StopSignBlock(FabricBlockSettings.copyOf(Blocks.IRON_BLOCK).hardness(-1f).nonOpaque().noBlockBreakParticles().sounds(SprintBlockSoundGroup.METAL)));

    ///////Level FUN Stuff//////
    public static final Block FUN_WALLPAPER = registerBlock("fun_wallpaper", funWall());
    // The same wall with the smile of the partygoers drawn on it in crayon
    public static final Block FUN_SMILE = registerBlock("fun_smile", funWall());
    // The foot of the walls, with the skirting board, and their top, under a cornice
    public static final Block FUN_WAINSCOT = registerBlock("fun_wainscot", funWall());
    public static final Block FUN_FRIEZE = registerBlock("fun_frieze", funWall());
    // The corners of the maze, where two walls meet
    public static final Block FUN_POST = registerBlock("fun_post", funWall());

    // The floors: carpet of an old arcade, and polished vinyl tiles, one to a block, where one dances and eats
    public static final Block FUN_CARPET = registerBlock("fun_carpet",
            new Block(FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).hardness(-1f).noBlockBreakParticles()));
    public static final Block FUN_TILE_WHITE = registerBlock("fun_tile_white", funSurface());
    public static final Block FUN_TILE_YELLOW = registerBlock("fun_tile_yellow", funSurface());
    public static final Block FUN_TILE_BLUE = registerBlock("fun_tile_blue", funSurface());

    // The light panels in the ceiling
    public static final Block FUN_LIGHT = registerBlock("fun_light",
            new Block(FabricBlockSettings.copyOf(Blocks.WHITE_CONCRETE).hardness(-1f).noBlockBreakParticles().luminance(15)));

    public static final Block FUN_CEILING = registerBlock("fun_ceiling",
            new Block(FabricBlockSettings.copyOf(Blocks.WHITE_CONCRETE).hardness(-1f).noBlockBreakParticles()));

    public static final Block CONFETTI = registerBlock("confetti",
            new net.minecraft.block.CarpetBlock(FabricBlockSettings.copyOf(Blocks.WHITE_CARPET).hardness(-1f).nonOpaque().noCollision().noBlockBreakParticles()));

    // Things of the party, sculpted (see MeshModel). The hanging and floating ones can be walked through
    public static final Block BALLOON_RED = registerBlock("balloon_red", balloon());
    public static final Block BALLOON_BLUE = registerBlock("balloon_blue", balloon());
    public static final Block BALLOON_YELLOW = registerBlock("balloon_yellow", balloon());
    public static final Block BALLOON_BUNCH = registerBlock("balloon_bunch", balloon());
    public static final Block GARLAND = registerBlock("garland",
            new FacingPropBlock(funProp().noCollision(), Block.createCuboidShape(0, 8, 6, 16, 16, 10)));
    public static final Block STREAMER = registerBlock("streamer",
            new PropBlock(funProp().noCollision(), Block.createCuboidShape(3, 0, 3, 13, 16, 13)));

    public static final Block PARTY_DOOR = registerBlock("party_door",
            new DoorBlock(FabricBlockSettings.copyOf(Blocks.OAK_DOOR).hardness(-1f).noBlockBreakParticles(), BlockSetType.OAK));

    // What a partygoer leaves on the wall beside a door it went through (see DoorPass)
    public static final Block PARTY_HANDPRINT = registerBlock("party_handprint",
            new WallText(funProp().noCollision()));

    public static final Block PARTY_TABLE = registerBlock("party_table", new PartyTableBlock(funProp()));
    public static final Block PARTY_CHAIR_RED = registerBlock("party_chair_red", chair());
    public static final Block PARTY_CHAIR_BLUE = registerBlock("party_chair_blue", chair());
    public static final Block PARTY_CHAIR_YELLOW = registerBlock("party_chair_yellow", chair());
    public static final Block PARTY_CAKE = registerBlock("party_cake",
            new PropBlock(funProp().luminance(8), Block.createCuboidShape(1, 0, 1, 15, 14, 15)));
    public static final Block PARTY_SETTING = registerBlock("party_setting",
            new PropBlock(funProp().noCollision(), Block.createCuboidShape(1, 0, 1, 15, 4, 15)));
    public static final Block PRESENT_RED = registerBlock("present_red", present());
    public static final Block PRESENT_BLUE = registerBlock("present_blue", present());
    public static final Block PRESENT_YELLOW = registerBlock("present_yellow", present());
    public static final Block SNACK_PLATE = registerBlock("snack_plate", new SnackPlateBlock(funProp().noCollision()));

    // The furniture of the hall
    public static final Block PARTY_PILLAR = registerBlock("party_pillar", new StackedBlock(funProp(),
            Block.createCuboidShape(2, 0, 2, 14, 16, 14), Block.createCuboidShape(2, 0, 2, 14, 16, 14)));
    public static final Block PARTY_CURTAIN = registerBlock("party_curtain", new StackedBlock(funProp(),
            Block.createCuboidShape(0, 0, 6, 16, 16, 10), Block.createCuboidShape(6, 0, 0, 10, 16, 16)));
    public static final Block PARTY_STAGE = registerBlock("party_stage",
            new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).noBlockBreakParticles().luminance(7)));
    public static final Block BALL_PIT = registerBlock("ball_pit",
            new PropBlock(funProp(), Block.createCuboidShape(0, 0, 0, 16, 13, 16)));
    public static final Block BALL_PIT_RIM = registerBlock("ball_pit_rim", new Block(funProp()));
    public static final Block ARCADE_CABINET = registerBlock("arcade_cabinet",
            new FacingPropBlock(funProp().luminance(9), Block.createCuboidShape(1, 0, 1, 15, 24, 15)));
    public static final Block FUN_SIGN = registerBlock("fun_sign",
            new FacingPropBlock(funProp().noCollision().luminance(12), Block.createCuboidShape(0, 0, 6, 16, 16, 10)));

    // The slides: moulded plastic for the arch and the tube, stairs up to the mouth, the trough inside
    public static final Block SLIDE_PLASTIC_RED = registerBlock("slide_plastic_red", slidePlastic());
    public static final Block SLIDE_PLASTIC_BLUE = registerBlock("slide_plastic_blue", slidePlastic());
    public static final Block SLIDE_PLASTIC_YELLOW = registerBlock("slide_plastic_yellow", slidePlastic());

    public static final Block SLIDE_STAIRS_RED = registerBlock("slide_stairs_red",
            new SlideStairsBlock(SLIDE_PLASTIC_RED.getDefaultState(), FabricBlockSettings.copyOf(SLIDE_PLASTIC_RED)));
    public static final Block SLIDE_STAIRS_BLUE = registerBlock("slide_stairs_blue",
            new SlideStairsBlock(SLIDE_PLASTIC_BLUE.getDefaultState(), FabricBlockSettings.copyOf(SLIDE_PLASTIC_BLUE)));
    public static final Block SLIDE_STAIRS_YELLOW = registerBlock("slide_stairs_yellow",
            new SlideStairsBlock(SLIDE_PLASTIC_YELLOW.getDefaultState(), FabricBlockSettings.copyOf(SLIDE_PLASTIC_YELLOW)));

    // A stretch of the round tube behind a mouth, seen from inside, and the ring of the mouth itself: only to look at
    public static final Block SLIDE_CHUTE_RED = registerBlock("slide_chute_red", chute());
    public static final Block SLIDE_CHUTE_BLUE = registerBlock("slide_chute_blue", chute());
    public static final Block SLIDE_CHUTE_YELLOW = registerBlock("slide_chute_yellow", chute());

    public static final Block SLIDE_MOUTH_RED = registerBlock("slide_mouth_red", mouth());
    public static final Block SLIDE_MOUTH_BLUE = registerBlock("slide_mouth_blue", mouth());
    public static final Block SLIDE_MOUTH_YELLOW = registerBlock("slide_mouth_yellow", mouth());

    private static FabricBlockSettings funProp() {
        return FabricBlockSettings.copyOf(Blocks.WHITE_WOOL).hardness(-1f).nonOpaque().noBlockBreakParticles();
    }

    private static Block funWall() {
        return new Block(FabricBlockSettings.copyOf(Blocks.OAK_PLANKS).hardness(-1f).noBlockBreakParticles());
    }

    private static Block balloon() {
        return new PropBlock(funProp().noCollision(), Block.createCuboidShape(4, 0, 4, 12, 16, 12));
    }

    private static Block chair() {
        return new FacingPropBlock(funProp(), VoxelShapes.union(Block.createCuboidShape(3, 0, 3, 13, 9, 13), Block.createCuboidShape(3, 9, 11, 13, 16, 13)));
    }

    private static Block present() {
        return new PropBlock(funProp(), Block.createCuboidShape(2, 0, 2, 14, 11, 14));
    }

    private static Block chute() {
        return new FacingPropBlock(slideSettings().nonOpaque(), Block.createCuboidShape(0, 0, 0, 16, 3, 16));
    }

    private static Block mouth() {
        return new SlideMouthBlock(slideSettings().nonOpaque().noCollision().luminance(10));
    }

    private static Block funSurface() {
        return new Block(FabricBlockSettings.copyOf(Blocks.WHITE_CONCRETE).hardness(-1f).noBlockBreakParticles());
    }

    private static FabricBlockSettings slideSettings() {
        return FabricBlockSettings.copyOf(Blocks.WHITE_CONCRETE).hardness(-1f).noBlockBreakParticles();
    }

    private static Block slidePlastic() {
        return new Block(slideSettings());
    }

    private static Block registerBlock(String name, Block block) {
        registerBlockItem(name, block);
        return Registry.register(Registries.BLOCK, new Identifier(SPBRevamped.MOD_ID, name), block);
    }
    private static Item registerBlockItem(String name, Block block) {
        return Registry.register(Registries.ITEM, new Identifier(SPBRevamped.MOD_ID, name),
                new BlockItem(block, new FabricItemSettings()));
    }

    public static void init() {

    }

}
