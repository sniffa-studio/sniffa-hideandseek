package studio.sniffa.hideandseek.client.mixin.cinema.entity;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.sniffa.hideandseek.client.cinema.scene.SeekerScene;

@Mixin(AvatarRenderer.class)
public abstract class ScenePhoneMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void hideandseek$pocketPhone(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo info) {
        if (SeekerScene.hidesPhone(state.id)) {
            state.rightHandItemState.clear();
            state.rightHandItemStack = net.minecraft.world.item.ItemStack.EMPTY;
        }
    }
}
