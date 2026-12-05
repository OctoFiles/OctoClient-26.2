package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Records a mace fight (aim direction and the rhythm of the hits) and plays it
 * back against the nearest target. Meant for private training worlds.
 */
public class MaceMacro extends Module implements Module.Tickable {
    private record Frame(int tick, float yaw, float pitch) {
    }

    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance while replaying.", 4.5, 0, 8, 0.1);
    private final NumberSetting maxFrames = new NumberSetting("max-frames",
            "Upper bound for a recording.", 200, 20, 1000, 20);
    private final BooleanSetting attackDuringPlayback = new BooleanSetting("attack",
            "Attacks the nearest target while replaying.", true);
    private final ActionSetting recordAction = new ActionSetting("Record",
            "Start or stop recording the current aim path", "Record", this::toggleRecording);
    private final ActionSetting playAction = new ActionSetting("Play",
            "Replay the recorded aim path", "Play", this::startPlayback);
    private final ActionSetting clearAction = new ActionSetting("Clear",
            "Delete the recording", "Clear", this::clear);

    private final List<Frame> frames = new ArrayList<>();
    private boolean recording;
    private int recordTick;
    private int playIndex;

    public MaceMacro() {
        super("MaceMacro", "Records and replays mace fight sequences.", 'M');
        addSetting(range);
        addSetting(maxFrames);
        addSetting(attackDuringPlayback);
        addSetting(recordAction);
        addSetting(playAction);
        addSetting(clearAction);
        requiresItem("mace");
    }

    private void toggleRecording() {
        recording = !recording;
        recordTick = 0;
        if (recording) {
            frames.clear();
            playIndex = 0;
        }
    }

    private void startPlayback() {
        recording = false;
        playIndex = 0;
    }

    private void clear() {
        frames.clear();
        playIndex = 0;
        recording = false;
    }

    @Override
    protected void onDisable() {
        recording = false;
        playIndex = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) {
            return;
        }
        if (recording) {
            if (frames.size() < maxFrames.getInt()) {
                frames.add(new Frame(recordTick++, client.player.getYRot(), client.player.getXRot()));
            }
            return;
        }
        if (playIndex >= frames.size()) {
            return;
        }
        Frame frame = frames.get(playIndex++);
        client.player.setYRot(frame.yaw());
        client.player.setXRot(frame.pitch());
        client.player.setYHeadRot(frame.yaw());
        if (!attackDuringPlayback.isEnabled()) {
            return;
        }
        LivingEntity target = AuraUtil.target(client, range.getValue(), "Players", true, true);
        if (target != null && client.player.getAttackStrengthScale(0.5f) >= 1f) {
            client.gameMode.attack(client.player, target);
            client.player.swing(InteractionHand.MAIN_HAND, false);
        }
    }
}
