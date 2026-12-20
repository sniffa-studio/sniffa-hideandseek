package studio.sniffa.hideandseek.client.mixin.winter.drink;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.winter.drink.SwappedKeys;

@Mixin(KeyMapping.class)
public abstract class SwappedKeysMixin {

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void hideandseek$swapHeld(CallbackInfoReturnable<Boolean> cir) {
        KeyMapping partner = SwappedKeys.INSTANCE.partner((KeyMapping) (Object) this);
        if (partner != null) {
            cir.setReturnValue(((KeyMappingAccess) partner).hideandseek$held());
        }
    }

    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void hideandseek$swapClick(CallbackInfoReturnable<Boolean> cir) {
        KeyMapping partner = SwappedKeys.INSTANCE.partner((KeyMapping) (Object) this);
        if (partner == null) {
            return;
        }
        KeyMappingAccess access = (KeyMappingAccess) partner;
        int clicks = access.hideandseek$clicks();
        if (clicks > 0) {
            access.hideandseek$clicks(clicks - 1);
        }
        cir.setReturnValue(clicks > 0);
    }
}
