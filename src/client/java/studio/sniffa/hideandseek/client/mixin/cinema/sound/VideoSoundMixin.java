package studio.sniffa.hideandseek.client.mixin.cinema.sound;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.cinema.video.VideoIntro;

@Mixin(SoundBufferLibrary.class)
public abstract class VideoSoundMixin {

    @Inject(method = "getStream", at = @At("HEAD"), cancellable = true)
    private void hideandseek$videoAudio(Identifier location, boolean looping, CallbackInfoReturnable<CompletableFuture<AudioStream>> info) {
        if (!VideoIntro.STREAM.equals(location)) {
            return;
        }
        AudioStream stream = VideoIntro.takeAudio();
        if (stream != null) {
            info.setReturnValue(CompletableFuture.completedFuture(stream));
        }
    }
}
