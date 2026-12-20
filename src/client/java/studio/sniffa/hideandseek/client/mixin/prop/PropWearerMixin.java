package studio.sniffa.hideandseek.client.mixin.prop;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.prop.Props;

@Mixin(EntityRenderDispatcher.class)
public abstract class PropWearerMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void hideandseek$hideCarrier(E entity, Frustum frustum, double x, double y, double z,
                                                           CallbackInfoReturnable<Boolean> info) {
        if (Props.hidesWearer(entity.getId())) {
            info.setReturnValue(false);
        }
    }
}
