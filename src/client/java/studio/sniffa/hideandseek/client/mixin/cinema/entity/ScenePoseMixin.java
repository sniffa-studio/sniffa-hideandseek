package studio.sniffa.hideandseek.client.mixin.cinema.entity;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene;

@Mixin(PlayerModel.class)
public abstract class ScenePoseMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void hideandseek$scenePose(AvatarRenderState state, CallbackInfo info) {
        SeekerScene.pose((HumanoidModel<?>) (Object) this, state.id);
    }
}
