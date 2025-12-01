package wtf.dettex.modules.impl.misc;

import wtf.dettex.event.EventHandler;
import wtf.dettex.event.impl.keyboard.KeyEvent;
import wtf.dettex.modules.api.Module;
import wtf.dettex.modules.api.ModuleCategory;
import wtf.dettex.modules.setting.implement.BindSetting;
import wtf.dettex.modules.setting.implement.ValueSetting;
import wtf.dettex.common.util.other.Instance;
import wtf.dettex.implement.features.draggables.Notifications;
import wtf.dettex.api.system.sound.SoundManager;

public class ElytraTarget extends Module {

    public static ElytraTarget getInstance() {
        return Instance.get(ElytraTarget.class);
    }

    public ValueSetting elytraFindRange = new ValueSetting("Target Range", "Distance to search for targets while flying with elytra")
            .setValue(32).range(6F, 64F);

    public ValueSetting elytraForward = new ValueSetting("Forward Value", "Forward boost value")
            .setValue(3).range(0F, 6F);

    final BindSetting forward = new BindSetting("Toggle Forward Key", "Toggle forward boost");

    public static boolean shouldElytraTarget = false;

    public ElytraTarget() {
        super("ElytraTarget", "Elytra Target", ModuleCategory.MISC);
        setup(elytraFindRange, elytraForward, forward);
    }

    @EventHandler
    private void onEventKey(KeyEvent e) {
        if (e.isKeyDown(forward.getKey())) {
            // Using a default volume value since we don't have access to Hud.getInstance().getModuleVolume()
            float volume = 1.0f;
            shouldElytraTarget = !shouldElytraTarget;
            Notifications.getInstance().addList("Elytra Forward " + (shouldElytraTarget ? "enabled!" : "disabled"), 1500, null);
            SoundManager.playSound(shouldElytraTarget ? SoundManager.ENABLE_MODULE : SoundManager.DISABLE_MODULE, volume, 1.0f);
        }
    }
}