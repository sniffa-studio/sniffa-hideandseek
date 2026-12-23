package studio.sniffa.hideandseek.client.mixin.cinema.view;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene;

@Mixin(Camera.class)
public abstract class SceneFovMixin {

    @Inject(method = "calculateFov(F)F", at = @At("RETURN"), cancellable = true)
    private void hideandseek$sceneFov(float partialTick, CallbackInfoReturnable<Float> fov) {
        if (SeekerScene.filming()) {
            fov.setReturnValue(fov.getReturnValueF() + SeekerScene.fovOffset());
        }
    }
}
