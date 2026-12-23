package studio.sniffa.hideandseek.client.mixin.winter.title;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.dialog.DialogScreens;
import net.minecraft.server.dialog.Dialog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.sniffa.hideandseek.client.ui.queue.WaitingRoom;

@Mixin(DialogScreens.class)
public abstract class WaitingRoomMixin {

    @Inject(method = "createFromData", at = @At("HEAD"), cancellable = true, require = 0)
    private static void hideandseek$waitingRoom(Dialog dialog, Screen previous, DialogConnectionAccess access,
                                                CallbackInfoReturnable<DialogScreen<?>> info) {
        DialogScreen<?> ours = WaitingRoom.swap(dialog, previous, access);
        if (ours != null) {
            info.setReturnValue(ours);
        }
    }
}
