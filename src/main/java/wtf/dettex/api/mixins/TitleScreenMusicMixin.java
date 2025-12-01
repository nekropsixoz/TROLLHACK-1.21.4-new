package wtf.dettex.api.mixins;

import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wtf.dettex.api.system.sound.SoundManager;

@Mixin(TitleScreen.class)
public class TitleScreenMusicMixin {
    
    private static boolean musicPlaying = false;
    
    @Inject(method = "init", at = @At("HEAD"))
    private void onInit(CallbackInfo ci) {
        if (!musicPlaying) {
            // Play the main menu music with the current volume setting
            SoundManager.playSound(SoundManager.MAINMENU_MUSIC, wtf.dettex.implement.screen.mainmenu.CustomMainMenu.musicVolume, 1.0f);
            musicPlaying = true;
        }
    }
    
    @Inject(method = "close", at = @At("HEAD"))
    private void onClose(CallbackInfo ci) {
        // Stop the music when leaving the title screen
        musicPlaying = false;
    }
}