package studio.sniffa.hideandseek.client.mixin.winter.drink;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingAccess {

    @Accessor("isDown")
    boolean hideandseek$held();

    @Accessor("clickCount")
    int hideandseek$clicks();

    @Accessor("clickCount")
    void hideandseek$clicks(int clicks);
}
