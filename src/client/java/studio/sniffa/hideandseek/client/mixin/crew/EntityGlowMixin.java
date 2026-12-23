package studio.sniffa.hideandseek.client.mixin.crew;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.crew.CrewView;
import studio.sniffa.hideandseek.client.seeker.radar.GlowSight;
import studio.sniffa.hideandseek.client.seeker.radar.ScanTags;

@Mixin(Entity.class)
public abstract class EntityGlowMixin {

    @Unique
    private static final int NOSE_RED = 0xFF3B3B;

    @Unique
    private static final int NOSE_GOLD = 0xFFD54A;

    @Unique
    private static final long FLICKER_MILLIS = 250L;

    @Unique
    private static final int FROST_BLUE = 0x8FD3FF;

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void hideandseek$noseColour(CallbackInfoReturnable<Integer> answer) {
        Entity self = (Entity) (Object) this;
        if (CrewView.INSTANCE.knows(self)) {
            return;
        }
        GlowSight glow = GlowSight.INSTANCE;
        if (glow.active() && glow.glowing(self)) {
            answer.setReturnValue(glow.getBlinking() ? hideandseek$flicker() : FROST_BLUE);
            return;
        }
        ScanTags tags = ScanTags.INSTANCE;
        if (!tags.any() || !tags.ready() || !tags.glowing(self)) {
            return;
        }
        answer.setReturnValue(hideandseek$flicker());
    }

    @Unique
    private static int hideandseek$flicker() {
        boolean gold = (System.currentTimeMillis() / FLICKER_MILLIS) % 2 == 0;
        return gold ? NOSE_GOLD : NOSE_RED;
    }

    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void hideandseek$outlineSonarContacts(CallbackInfoReturnable<Boolean> answer) {
        Entity self = (Entity) (Object) this;

        if (CrewView.INSTANCE.knows(self)) {
            answer.setReturnValue(true);
            return;
        }

        GlowSight glow = GlowSight.INSTANCE;
        if (glow.active() && glow.glowing(self)) {
            answer.setReturnValue(true);
            return;
        }

        ScanTags tags = ScanTags.INSTANCE;
        if (tags.any() && tags.ready() && tags.glowing(self)) {
            answer.setReturnValue(true);
        }
    }
}
