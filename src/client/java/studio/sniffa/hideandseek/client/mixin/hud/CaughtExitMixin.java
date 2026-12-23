package studio.sniffa.hideandseek.client.mixin.hud;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import studio.sniffa.hideandseek.client.ui.exit.CaughtExit;

@Mixin(Gui.class)
public abstract class CaughtExitMixin {

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen hideandseek$caughtExit(Screen screen) {
        return CaughtExit.swap(screen);
    }
}
