package com.sp.mixin.skinstolen;

import com.sp.cca_stuff.InitializeComponents;
import com.sp.cca_stuff.PlayerComponent;
import com.sp.entity.client.SkinWalkerCapturedFlavorText;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen{

    protected ChatScreenMixin(Text title) {
        super(title);
    }

    @Redirect(method = "sendMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayNetworkHandler;sendChatMessage(Ljava/lang/String;)V"))
    private void noOneCanHearYouScream(ClientPlayNetworkHandler instance, String content){
        PlayerComponent component = InitializeComponents.PLAYER.get(this.client.player);

        if(!component.hasBeenCaptured() && !component.isFunDead()){
            // The SkinWalker hears chat on the server (ServerMessageEvents in SPBRevamped), so it also works on dedicated servers.
            instance.sendChatMessage(content);
        } else {
            SkinWalkerCapturedFlavorText.triedToChat = true;
        }
    }

    @Redirect(method = "sendMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayNetworkHandler;sendChatCommand(Ljava/lang/String;)V"))
    private void noOneCanHearYouScream2(ClientPlayNetworkHandler instance, String content){
        PlayerComponent component2 = InitializeComponents.PLAYER.get(this.client.player);

        String command = content.split(" ", 2)[0].toLowerCase(java.util.Locale.ROOT);
        boolean message = java.util.Set.of("msg", "tell", "w", "teammsg", "tm", "me", "say").contains(command);
        if (component2.isFunDead() && message && !this.client.player.hasPermissionLevel(2)) {
            this.client.player.sendMessage(net.minecraft.text.Text.translatable("spb-revamped.fun.dead.chat").formatted(net.minecraft.util.Formatting.DARK_RED), true);
        } else if(!component2.hasBeenCaptured() || content.contains("release")){
            instance.sendChatCommand(content);
        } else {
            SkinWalkerCapturedFlavorText.triedToChat = true;
        }
    }
}
