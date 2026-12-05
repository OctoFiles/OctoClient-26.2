package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Keeps the mace target stable instead of re-picking a target every tick. */
public class MaceTarget extends Module implements Module.Tickable {
    private static MaceTarget instance;

    private final ModeSetting targets = new ModeSetting("targets",
            "Which entities can be locked.", "Players", List.of("Players", "Mobs", "All"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance to lock a target.", 6.0, 0, 12, 0.5);
    private final NumberSetting holdRange = new NumberSetting("hold-range",
            "A locked target is kept up to this distance.", 9.0, 0, 16, 0.5);
    private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends",
            "Never locks friends.", true);
    private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative",
            "Ignores creative players.", true);
    private final BooleanSetting announce = new BooleanSetting("announce",
            "Shows target changes in the action bar.", false);

    private int lockedId = -1;
    private int lostTicks;

    public MaceTarget() {
        super("MaceTarget", "Manages the selected target for mace attacks.", 'T');
        addSetting(targets);
        addSetting(range);
        addSetting(holdRange);
        addSetting(ignoreFriends);
        addSetting(ignoreCreative);
        addSetting(announce);
        requiresItem("mace");
        instance = this;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null) {
            lockedId = -1;
            return;
        }
        LivingEntity current = lockedTarget(client);
        if (current != null) {
            lostTicks = 0;
            return;
        }
        if (lockedId >= 0 && ++lostTicks < 12) {
            return;
        }
        LivingEntity best = AuraUtil.target(client, range.getValue(), targets.getValue(),
                ignoreFriends.isEnabled(), ignoreCreative.isEnabled());
        if (best == null) {
            if (lostTicks > 24) {
                lockedId = -1;
            }
            return;
        }
        boolean changed = best.getId() != lockedId;
        lockedId = best.getId();
        lostTicks = 0;
        if (changed && announce.isEnabled()) {
            client.player.sendOverlayMessage(Component.literal("Mace target: " + best.getName().getString()));
        }
    }

    @Override
    protected void onDisable() {
        lockedId = -1;
        lostTicks = 0;
    }

    /** The locked living target, or {@code null} when it left the hold range. */
    static LivingEntity lockedTarget(Minecraft client) {
        MaceTarget module = instance;
        if (module == null || !module.isEnabled() || client.player == null || client.level == null
                || module.lockedId < 0) {
            return null;
        }
        if (!(client.level.getEntity(module.lockedId) instanceof LivingEntity living)
                || !living.isAlive() || living.isDeadOrDying()) {
            return null;
        }
        if (AuraUtil.hitboxDistance(client.player, living) > module.holdRange.getValue()) {
            return null;
        }
        return living;
    }
}
