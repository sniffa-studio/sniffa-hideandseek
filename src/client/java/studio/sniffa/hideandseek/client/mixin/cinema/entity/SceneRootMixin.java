package studio.sniffa.hideandseek.client.mixin.cinema.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene;

@Mixin(LivingEntityRenderer.class)
public abstract class SceneRootMixin {

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
    private void hideandseek$sceneRoot(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo info) {
        if (state instanceof AvatarRenderState avatar) {
            SeekerScene.root(avatar.id, poseStack);
        }
    }
}
