package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Removes the back/forward arrows from OneConfig's title bar and lets the page title start at the
 * left edge of the header.
 *
 * <p>OneConfig's {@code Header} hardcodes the two navigation buttons as
 * {@code IconButton("left-arrow", ...)} / {@code IconButton("right-arrow", ...)} with a
 * {@code 32.dp} size. Those composables cannot be redirected (their JVM names are Kotlin-mangled),
 * so the icon names are blanked and the two size constants collapsed to {@code 0.dp}; the header
 * row then starts with the title. The third {@code 32.dp} icon button in the header (the close
 * button) is left alone.</p>
 */
@Mixin(targets = "org.polyfrost.oneconfig.internal.ui.components.HeaderKt")
public abstract class OneConfigHeaderArrowsMixin {
    private static final String BLANK = " ";

    @ModifyConstant(method = "Header", constant = @Constant(stringValue = "left-arrow"),
            require = 1)
    private static String octoclient$hideLeftArrow(String icon) {
        return BLANK;
    }

    @ModifyConstant(method = "Header", constant = @Constant(stringValue = "right-arrow"),
            require = 1)
    private static String octoclient$hideRightArrow(String icon) {
        return BLANK;
    }

    /** First {@code 32} constant of the header: the left arrow's {@code Modifier.size(32.dp)}. */
    @ModifyConstant(method = "Header", constant = @Constant(intValue = 32, ordinal = 0),
            require = 1)
    private static int octoclient$collapseLeftArrow(int size) {
        return 0;
    }

    /** Second {@code 32} constant of the header: the right arrow's {@code Modifier.size(32.dp)}. */
    @ModifyConstant(method = "Header", constant = @Constant(intValue = 32, ordinal = 1),
            require = 1)
    private static int octoclient$collapseRightArrow(int size) {
        return 0;
    }
}
