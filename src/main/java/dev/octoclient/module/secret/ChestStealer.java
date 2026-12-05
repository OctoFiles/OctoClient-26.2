package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Moves container contents into the inventory while the container is open. */
public class ChestStealer extends Module implements Module.Tickable {
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between two stacks.", 2, 0, 20, 1);
    private final NumberSetting maxStacks = new NumberSetting("max-stacks",
            "How many stacks to move per screen.", 27, 1, 64, 1);
    private final BooleanSetting stopWhenFull = new BooleanSetting("stop-when-full",
            "Stops when the inventory has no free slot.", true);

    private int timer;
    private int moved;

    public ChestStealer() {
        super("ChestStealer", "Empties containers into your inventory.", 'C');
        addSetting(delay);
        addSetting(maxStacks);
        addSetting(stopWhenFull);
    }

    @Override
    protected void onDisable() {
        timer = 0;
        moved = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
            timer = 0;
            moved = 0;
            return;
        }
        if (timer > 0) {
            timer--;
            return;
        }
        if (moved >= maxStacks.getInt()) {
            return;
        }
        AbstractContainerMenu menu = screen.getMenu();
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot.container == client.player.getInventory() || !slot.hasItem()) {
                continue;
            }
            if (stopWhenFull.isEnabled() && client.player.getInventory().getFreeSlot() < 0) {
                return;
            }
            client.gameMode.handleContainerInput(menu.containerId, index, 0,
                    ContainerInput.QUICK_MOVE, client.player);
            moved++;
            timer = Math.max(0, delay.getInt());
            return;
        }
    }
}
