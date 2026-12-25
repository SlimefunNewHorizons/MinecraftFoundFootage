package com.sp.render.hud;

import com.sp.entity.custom.SlideSeatEntity;
import com.sp.world.fun.SlideCamera;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/**
 * In each level a FUN slide goes through, its name for a while, like a camcorder title: a small red "● REC", the name
 * in big letters and a short line under it, fading in and out.
 */
public class SlideTitleHud implements HudRenderCallback {
    /**
     * The rider's camera on {@code seat} this frame.
     */
    public static SlideCamera.View view(SlideSeatEntity seat, float tickDelta) {
        // The point the client seat shows, the same one the camera is moving to this frame
        return SlideCamera.at(seat.ride(), seat.tubeStep(tickDelta));
    }

    @Override
    public void onHudRender(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !(client.player.getVehicle() instanceof SlideSeatEntity seat)) return;
        SlideCamera.View view = view(seat, tickDelta);
        List<String> levels = seat.levels();
        if (view.level() < 0 || view.title() <= 0) return;

        String id = levels.get(view.level());
        Text name = Text.literal(Text.translatable("spb-revamped.level." + id + ".name").getString().toUpperCase(Locale.ROOT));
        Text description = Text.translatable("spb-revamped.level." + id + ".desc");
        // Text with almost no alpha is drawn opaque, so start the fade a little above zero
        int alpha = Math.max(8, (int) (view.title() * 255)) << 24;
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        int y = height * 2 / 3;
        // Some of the levels are as white as the letters
        context.fill(0, y - 6, width, y + 40, (int) (view.title() * 120) << 24);

        context.getMatrices().push();
        context.getMatrices().translate(width / 2.0F, y, 0);
        context.getMatrices().scale(2.5F, 2.5F, 1);
        int nameWidth = client.textRenderer.getWidth(name);
        context.drawTextWithShadow(client.textRenderer, name, -nameWidth / 2, 0, alpha | 0xFFFFFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("● REC"), -nameWidth / 2 - client.textRenderer.getWidth("● REC ") - 2, 2, alpha | 0xE02020);
        context.getMatrices().pop();
        int descriptionWidth = client.textRenderer.getWidth(description);
        context.drawTextWithShadow(client.textRenderer, description, (width - descriptionWidth) / 2, y + 26, alpha | 0xD8D8D8);
    }
}
