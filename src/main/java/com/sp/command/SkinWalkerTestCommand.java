package com.sp.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sp.cca_stuff.InitializeComponents;
import com.sp.entity.custom.SkinWalkerEntity;
import com.sp.entity.voice.FormantVoice;
import com.sp.entity.voice.ResponseGenerator;
import com.sp.entity.voice.VoiceTranscriber;
import com.sp.init.ModEntities;
import com.sp.sounds.voicechat.BackroomsVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tries the SkinWalker's answers without having to be hunted by one.
 * <ul>
 *     <li>{@code /skinwalkertest say <message>}: answers the message as if it was written in chat.</li>
 *     <li>{@code /skinwalkertest listen}: toggles test mode. While on, what the player writes in chat or says in voice
 *     chat (transcribed if speech-to-text is on) is answered by a test SkinWalker instead of the real ones.</li>
 * </ul>
 * The answer is shown in chat with its language and matched keyword, and spoken next to the player with the robotic
 * voice through Simple Voice Chat.
 */
public class SkinWalkerTestCommand {
    private static final Set<UUID> LISTENING = ConcurrentHashMap.newKeySet();

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("skinwalkertest")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("say")
                        .then(CommandManager.argument("message", StringArgumentType.greedyString())
                                .executes(context -> {
                                    answer(context.getSource().getPlayerOrThrow(), StringArgumentType.getString(context, "message"), null);
                                    return 1;
                                })))
                .then(CommandManager.literal("listen")
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                            boolean on = LISTENING.add(player.getUuid());
                            if (!on) LISTENING.remove(player.getUuid());
                            context.getSource().sendFeedback(() -> Text.literal(on
                                    ? "SkinWalker test: ON. Write in chat or talk in voice chat, the test SkinWalker answers."
                                    : "SkinWalker test: OFF.").formatted(Formatting.YELLOW), false);
                            return 1;
                        })));
    }

    public static boolean isListening(UUID player) {
        return LISTENING.contains(player);
    }

    public static void forget(UUID player) {
        LISTENING.remove(player);
    }

    /**
     * @param text     what the player wrote or said, or null if they only talked (no transcription).
     * @param language the language of the text if known for sure, null to detect it.
     */
    public static void answer(ServerPlayerEntity player, String text, String language) {
        // Voice transcriptions arrive from another thread
        player.getServer().execute(() -> {
            SkinWalkerEntity walker = ModEntities.SKIN_WALKER_ENTITY.create(player.getServerWorld());
            if (walker == null) return;
            walker.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), 0, 0);

            String input = text == null ? "voice_" + player.getName().getString() : text;
            String hint = language != null ? language : text == null ? VoiceTranscriber.modelLanguage() : null;
            ResponseGenerator.ResponseResult result = InitializeComponents.SKIN_WALKER.get(walker).getResponseGenerator()
                    .generateResponse(input, walker, hint);
            walker.discard();
            if (result == null) return;

            player.sendMessage(Text.literal("[SkinWalker test] ").formatted(Formatting.DARK_RED)
                    .append(Text.literal("heard: ").formatted(Formatting.GRAY))
                    .append(Text.literal(text == null ? "(voice, no transcription)" : text).formatted(Formatting.WHITE))
                    .append(Text.literal(" | " + result.language + " | " + (result.matchedKeyword == null ? "generic" : result.matchedKeyword)
                            + " | +" + result.latencyModifier + " ms").formatted(Formatting.DARK_GRAY)));
            player.sendMessage(Text.literal("<SkinWalker> ").formatted(Formatting.DARK_RED)
                    .append(Text.literal(result.text).formatted(Formatting.WHITE)));
            speak(player, result.text);
        });
    }

    private static void speak(ServerPlayerEntity player, String text) {
        VoicechatServerApi api = BackroomsVoicechatPlugin.voicechatApi;
        if (api == null) return;
        short[] audio = FormantVoice.speak(text, 120);
        if (audio.length == 0) return;
        LocationalAudioChannel channel = api.createLocationalAudioChannel(UUID.randomUUID(), api.fromServerLevel(player.getServerWorld()),
                api.createPosition(player.getX(), player.getEyeY(), player.getZ()));
        if (channel == null) return;
        api.createAudioPlayer(channel, api.createEncoder(), audio).startPlaying();
    }
}
