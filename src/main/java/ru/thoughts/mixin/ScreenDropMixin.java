package ru.thoughts.mixin;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.thoughts.VoiceDrop;

/** Ловит файлы, перетащенные в окно игры, пока открыты настройки мода. */
@Mixin(Screen.class)
public class ScreenDropMixin {
    @Inject(method = "onFilesDrop", at = @At("HEAD"), require = 0)
    private void thoughts$onDrop(List<Path> files, CallbackInfo info) {
        VoiceDrop.accept((Screen) (Object) this, files);
    }
}
