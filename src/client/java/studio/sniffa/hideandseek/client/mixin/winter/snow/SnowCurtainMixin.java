package studio.sniffa.hideandseek.client.mixin.winter.snow;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.winter.weather.SnowClouds;

@Mixin(EntityRenderDispatcher.class)
public abstract class SnowCurtainMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void hideandseek$hiddenInSnow(E entity, Frustum frustum, double x, double y, double z,
                                                           CallbackInfoReturnable<Boolean> info) {
        if (entity instanceof LivingEntity && SnowClouds.hides(entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ())) {
            info.setReturnValue(false);
        }
    }
}
