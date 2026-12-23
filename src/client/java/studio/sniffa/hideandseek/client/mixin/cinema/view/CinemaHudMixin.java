package studio.sniffa.hideandseek.client.mixin.cinema.view;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.sniffa.hideandseek.client.cinema.Cinema;
import studio.sniffa.hideandseek.client.cinema.video.VideoIntro;

@Mixin(Hud.class)
public abstract class CinemaHudMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void hideandseek$letterbox(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        if (VideoIntro.covers()) {
            VideoIntro.draw(graphics);
            info.cancel();
            return;
        }
        Cinema.drawVeil(graphics);
        if (!Cinema.takesOver()) {
            return;
        }
        Cinema.drawBars(graphics);
        info.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void hideandseek$letterboxOverTheHud(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        if (Cinema.showing() && !Cinema.takesOver()) {
            Cinema.drawBars(graphics);
        }
    }
}
