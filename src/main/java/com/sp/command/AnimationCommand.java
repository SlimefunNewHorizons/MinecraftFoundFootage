package com.sp.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sp.SPBRevamped;
import com.sp.cca_stuff.InitializeComponents;
import com.sp.cca_stuff.PlayerComponent;
import com.sp.entity.custom.PartygoerEntity;
import com.sp.init.BackroomsLevels;
import com.sp.init.ModEntities;
import com.sp.util.TickScheduler;
import com.sp.world.fun.CatchPose;
import com.sp.world.fun.SlideColor;
import com.sp.world.levels.BackroomsLevel;
import com.sp.world.levels.custom.FunBackroomsLevel;
import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Plays the mod's animations again on demand, to look at them without going through the whole route: falling into
 * Level 0, arriving at a level, waking up, being caught by a partygoer and riding a FUN slide.
 */
public class AnimationCommand {
    // The partygoer of a catch preview stays a bit longer than the catch itself, then goes
    private static final int CATCH_PREVIEW_TICKS = FunBackroomsLevel.CATCH_TICKS + 30;

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("animation")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("level0_entry")
                        .executes(context -> level0Entry(context.getSource().getPlayerOrThrow())))
                .then(CommandManager.literal("arrival")
                        .then(CommandManager.argument("level", StringArgumentType.word())
                                .suggests((context, builder) -> CommandSource.suggestMatching(
                                        BackroomsLevels.BACKROOMS_LEVELS.stream().map(BackroomsLevel::getLevelId), builder))
                                .executes(context -> arrival(context.getSource(), StringArgumentType.getString(context, "level")))))
                .then(CommandManager.literal("wake_up")
                        .executes(context -> {
                            SPBRevamped.sendWakeUpPacket(context.getSource().getPlayerOrThrow());
                            return 1;
                        }))
                .then(CommandManager.literal("fun_catch")
                        .then(CommandManager.argument("side", StringArgumentType.word())
                                .suggests((context, builder) -> CommandSource.suggestMatching(names(CatchPose.Side.values()), builder))
                                .executes(context -> funCatch(context.getSource(), StringArgumentType.getString(context, "side"), false))
                                .then(CommandManager.argument("crouching", BoolArgumentType.bool())
                                        .executes(context -> funCatch(context.getSource(), StringArgumentType.getString(context, "side"),
                                                BoolArgumentType.getBool(context, "crouching"))))))
                .then(CommandManager.literal("fun_slide")
                        .then(CommandManager.argument("color", StringArgumentType.word())
                                .suggests((context, builder) -> CommandSource.suggestMatching(names(SlideColor.values()), builder))
                                .executes(context -> funSlide(context.getSource(), StringArgumentType.getString(context, "color"))))));
    }

    private static String[] names(Enum<?>[] values) {
        return Arrays.stream(values).map(v -> v.name().toLowerCase(Locale.ROOT)).toArray(String[]::new);
    }

    // The same fall as suffocating in an overworld wall, without the wall
    private static int level0Entry(ServerPlayerEntity player) {
        ServerWorld level0 = player.getServer().getWorld(BackroomsLevels.LEVEL0_WORLD_KEY);
        if (level0 == null) return 0;
        PlayerComponent component = InitializeComponents.PLAYER.get(player);
        if (!BackroomsLevels.isInBackrooms(player.getWorld().getRegistryKey())) {
            component.enterBackroomsInventory();
        }
        component.sync();
        FabricDimensions.teleport(player, level0, new TeleportTarget(new Vec3d(1.5, 22, 1.5), Vec3d.ZERO, player.getYaw(), player.getPitch()));
        component.setDoingCutscene(true);
        component.sync();
        return 1;
    }

    private static int arrival(ServerCommandSource source, String levelId) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<BackroomsLevel> to = BackroomsLevels.getById(levelId);
        if (to.isEmpty()) {
            source.sendError(Text.literal("Unknown level: " + levelId));
            return 0;
        }
        Optional<BackroomsLevel> from = BackroomsLevels.getLevel(player.getWorld());
        if (from.isEmpty() || !BackroomsLevels.isInBackrooms(player.getWorld().getRegistryKey())) {
            source.sendError(Text.literal("Enter the Backrooms first (for example with /level level0)"));
            return 0;
        }
        PlayerComponent component = InitializeComponents.PLAYER.get(player);
        if (component.currentTransition != null) {
            source.sendError(Text.literal("Already moving between levels"));
            return 0;
        }
        component.startTransition(from.get(), to.get());
        return 1;
    }

    // A still partygoer next to the player, on the asked side, and the catch played against it
    private static int funCatch(ServerCommandSource source, String sideName, boolean crouching) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        CatchPose.Side side;
        try {
            side = CatchPose.Side.valueOf(sideName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendError(Text.literal("Unknown side: " + sideName));
            return 0;
        }
        ServerWorld world = player.getServerWorld();
        PartygoerEntity partygoer = ModEntities.PARTYGOER.create(world);
        if (partygoer == null) return 0;

        Vec3d offset = sideOffset(player.getYaw(), side);
        Vec3d at = player.getPos().add(offset.multiply(1.2));
        float facePlayer = (float) Math.toDegrees(Math.atan2(offset.x, -offset.z));
        partygoer.setMode(PartygoerEntity.Mode.MAZE);
        partygoer.refreshPositionAndAngles(at.x, at.y, at.z, facePlayer, 0);
        partygoer.setHeadYaw(facePlayer);
        partygoer.setAiDisabled(true);
        partygoer.setInvulnerable(true);
        partygoer.addCommandTag(PreviewEntityCommand.PREVIEW_TAG);
        world.spawnEntity(partygoer);

        CatchPose pose = new CatchPose(side, crouching);
        partygoer.setCatchPose(pose);
        SPBRevamped.sendFunCatchPacket(player, partygoer.getId(), pose);
        TickScheduler.SERVER.schedule(CATCH_PREVIEW_TICKS, partygoer::discard);
        return 1;
    }

    /**
     * One block towards {@code side} of a player looking at {@code yawDegrees}. Facing +Z (yaw 0) forward is +Z and
     * the right hand is -X, as in {@link CatchPose#classify}.
     */
    static Vec3d sideOffset(float yawDegrees, CatchPose.Side side) {
        float yaw = yawDegrees * MathHelper.RADIANS_PER_DEGREE;
        Vec3d forward = new Vec3d(-MathHelper.sin(yaw), 0, MathHelper.cos(yaw));
        Vec3d right = new Vec3d(-MathHelper.cos(yaw), 0, -MathHelper.sin(yaw));
        return switch (side) {
            case FRONT -> forward;
            case BACK -> forward.negate();
            case RIGHT -> right;
            case LEFT -> right.negate();
        };
    }

    // A slide ride that ends back in the lobby: no round, no maze, no death
    private static int funSlide(ServerCommandSource source, String colorName) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        SlideColor color;
        try {
            color = SlideColor.valueOf(colorName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            source.sendError(Text.literal("Unknown slide: " + colorName));
            return 0;
        }
        FunBackroomsLevel fun = (FunBackroomsLevel) BackroomsLevels.FUN_BACKROOMS_LEVEL;
        ServerWorld world = player.getServer().getWorld(BackroomsLevels.FUN_WORLD_KEY);
        if (world == null) return 0;
        if (player.getWorld() != world) {
            if (!BackroomsLevels.isInBackrooms(player.getWorld().getRegistryKey())) {
                source.sendError(Text.literal("Enter the Backrooms first (for example with /level level0)"));
                return 0;
            }
            player.fallDistance = 0;
            FabricDimensions.teleport(player, world, new TeleportTarget(fun.getSpawnPos(), Vec3d.ZERO, 180, 0));
        }
        if (player.hasVehicle()) {
            source.sendError(Text.literal("Get off what you are riding first"));
            return 0;
        }
        if (!fun.slidesReady(world)) {
            source.sendFeedback(() -> Text.literal("Preparing the slides, run the command again in a few seconds"), false);
            return 0;
        }
        fun.seat(world, player, color, true);
        return 1;
    }
}
