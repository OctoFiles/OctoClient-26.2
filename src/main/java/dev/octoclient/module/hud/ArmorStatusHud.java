package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Armor + offhand as icon chips with durability percentages.
 *
 * <p>The render path allocates nothing per frame: the slots, widths and percent
 * strings live in fixed arrays and a percent string is only rebuilt when that
 * slot's damage value actually changes.</p>
 */
public class ArmorStatusHud extends HudModule {
    private final NumberSetting scale = new NumberSetting("Scale", "Icon size", 1.0, 0.7, 2.0, 0.1);
    private final ModeSetting orientation = new ModeSetting("Orientation", "Chip layout",
            "Horizontal", List.of("Horizontal", "Vertical"));
    private final BooleanSetting showPercent = new BooleanSetting("Percent", "Show durability percentage", true);
    private final BooleanSetting showOffhand = new BooleanSetting("Offhand", "Include the offhand slot", true);

    /** Reused every frame: four armor slots plus the offhand. */
    private final ItemStack[] items = new ItemStack[5];
    private final int[] chipWs = new int[5];
    private final String[] percents = new String[5];
    private final int[] cachedDamage = new int[5];
    private final int[] cachedMax = new int[5];
    private final boolean[] percentValid = new boolean[5];

    private float appearAnim;

    public ArmorStatusHud() {
        super("Armor Status", "Armor durability at a glance", 'A');
        addSetting(scale);
        addSetting(orientation);
        addSetting(showPercent);
        addSetting(showOffhand);
        this.x = 70;
        this.y = 130;
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        if (ctx.player() == null) {
            return;
        }
        appearAnim = Anim.approach(appearAnim, 1, 0.4f, tickDelta);
        int alpha = (int) (Anim.clamp01(appearAnim) * 255);

        float s = scale.getFloat();
        int iconSize = (int) (16 * s);
        int chipH = iconSize + 8;
        int chipPad = 6;
        int gap = 3;
        int pad = 4;

        items[0] = ctx.getArmor(EquipmentSlot.HEAD);
        items[1] = ctx.getArmor(EquipmentSlot.CHEST);
        items[2] = ctx.getArmor(EquipmentSlot.LEGS);
        items[3] = ctx.getArmor(EquipmentSlot.FEET);
        items[4] = showOffhand.isEnabled() ? ctx.getOffhand() : ItemStack.EMPTY;

        // Compact in place; writing to index <= read index is safe.
        int shown = 0;
        for (int i = 0; i < items.length; i++) {
            if (!items[i].isEmpty()) {
                items[shown++] = items[i];
            }
        }
        if (shown == 0) {
            appearAnim = Anim.approach(appearAnim, 0, 0.4f, tickDelta);
            return;
        }

        int totalMain = 0;
        for (int i = 0; i < shown; i++) {
            String pct = percentText(items[i], i);
            int w = pad * 2 + iconSize + (pct.isEmpty() ? 0 : chipPad + ctx.textWidth(pct));
            chipWs[i] = w;
            totalMain += w + gap;
        }
        totalMain -= gap;

        boolean horizontal = !"Vertical".equals(orientation.getValue());
        int width;
        int height;
        if (horizontal) {
            width = totalMain + pad * 2;
            height = chipH + pad * 2;
        } else {
            width = chipWs[0] + pad * 2;
            height = shown * (chipH + gap) - gap + pad * 2;
        }
        this.width = width;
        this.height = height;

        drawPanel(ctx, (int) x, (int) y, width, height, cornerRadiusPx(), 0x8E97C4, 0.94f, 0f, 70);

        float cx = x + pad;
        float cy = y + pad;
        for (int i = 0; i < shown; i++) {
            ItemStack stack = items[i];
            Draw.roundedRect(ctx.gfx, (int) cx, (int) cy, chipWs[i], chipH, 6,
                    Theme.withAlpha(Theme.DARK_900, (int) (0.8f * alpha)));
            ctx.outline(cx, cy, cx + chipWs[i], cy + chipH, Theme.withAlpha(Theme.DARK_700, alpha));
            ctx.drawItem(stack, cx + pad, cy + 4);

            String pct = percents[i];
            if (!pct.isEmpty()) {
                int pctX = (int) (cx + pad + iconSize + chipPad);
                ctx.drawText(pct, pctX, cy + (chipH - ctx.textHeight()) / 2f + 1,
                        Theme.withAlpha(durabilityColor(stack), alpha), false);
            }

            if (horizontal) {
                cx += chipWs[i] + gap;
            } else {
                cy += chipH + gap;
            }
        }
    }

    /**
     * Percent label of one slot. The string is rebuilt only when that slot's
     * damage or max damage changed, so standing still allocates nothing.
     */
    private String percentText(ItemStack stack, int slot) {
        int max = stack.getMaxDamage();
        if (!showPercent.isEnabled() || max <= 0) {
            return "";
        }
        int damage = stack.getDamageValue();
        if (percentValid[slot] && damage == cachedDamage[slot] && max == cachedMax[slot]) {
            return percents[slot];
        }
        cachedDamage[slot] = damage;
        cachedMax[slot] = max;
        percentValid[slot] = true;
        int pct = Math.round(100f * (max - damage) / max);
        percents[slot] = pct + "%";
        return percents[slot];
    }

    private static int durabilityColor(ItemStack stack) {
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return Theme.TEXT_SECONDARY;
        }
        int pct = Math.round(100f * (max - stack.getDamageValue()) / max);
        if (pct > 60) {
            return Theme.TEXT_SECONDARY;
        }
        if (pct > 25) {
            return Theme.YELLOW;
        }
        return Theme.RED;
    }
}
