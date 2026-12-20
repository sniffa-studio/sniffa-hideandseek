package studio.sniffa.hideandseek.client.mixin.cinema.sound;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.cinema.IntroMusic;

@Mixin(SoundManager.class)
public abstract class IntroThunderMixin {

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void hideandseek$quietThunder(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> info) {
        if (IntroMusic.silences(sound.getIdentifier())) {
            info.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
}
