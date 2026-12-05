@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.octoclient.module.settings.ClientSettings
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

private val CARD_BG = Color(0xFF2B2D3A)
private val CARD_BORDER = Color(0x1FFFFFFF)
private val ACCENT = Color(0xFFC4A6FF)
private val TEXT_DIM = Color(0xFF9AA0B4)
private val SAMPLE_SCENE_TOP = Color(0xFF8A93A6)
private val SAMPLE_SCENE_BOTTOM = Color(0xFF545C6C)

/** How many thumbnails fit side by side. */
private const val COLUMNS = 5

/**
 * One entry of the style gallery: the style name plus the numbers its surface is
 * built from.
 *
 * <p>Theme styles read their palette from [PolyTheme], the client's own styles use
 * the same four values their renderer uses. [surface] is the treatment the HUD
 * applies on top of the palette, so a thumbnail differs from its neighbour even
 * when two OneConfig palettes are nearly identical.</p>
 */
private class StyleLook(
    val name: String,
    val background: Int,
    val border: Int,
    val text: Int,
    val muted: Int,
    val surface: PolyTheme.Surface,
    val treatment: String
)

/**
 * The Styles entry of the OneConfig sidebar: every card style as a thumbnail and
 * one sample panel that always shows the style currently applied.
 *
 * <p>Clicking a thumbnail applies that style to every module card and HUD panel at
 * once (the same push "All Module Styles" performs), so the sample panel and the
 * in-game widgets switch live.</p>
 */
@OptIn(ExperimentalOneConfigUiApi::class)
class StylesOneConfigPage : OneConfigPage(
    "octoclient:styles",
    PageText.Companion.translatable("octoclient.page.styles", "Styles"),
    "paintbrush",
    PageGroup.MODS_AND_OPTIONS
) {
    override val order: Int = 2

    @Composable
    override fun Content() {
        StylesGallery()
    }
}

@Composable
fun StylesGallery() {
    val looks = remember { styleLooks() }
    var version by remember { mutableIntStateOf(0) }
    val applied = remember(version) { appliedStyleName() }
    val shown = looks.firstOrNull { it.name == applied } ?: looks.first()

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(
            text = "Module Style",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Click a style to apply it to every module card and HUD panel.",
            color = TEXT_DIM,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(10.dp))
        SamplePanel(shown, Modifier.fillMaxWidth().height(72.dp))
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(looks) { look ->
                StyleCard(look, look.name == applied) {
                    ClientSettings.applyModuleStyle(look.name)
                    version++
                }
            }
        }
    }
}

/** The large panel at the top: the applied style drawn over a stand-in scene. */
@Composable
private fun SamplePanel(look: StyleLook, modifier: Modifier) {
    Column(modifier) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.verticalGradient(listOf(SAMPLE_SCENE_TOP, SAMPLE_SCENE_BOTTOM)),
                    size = size
                )
                drawSheet(look, width = size.width * 0.86f, height = size.height * 0.62f)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "OCTOCLIENT",
                    color = Color(look.text),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "120 FPS   |   8 ms",
                    color = Color(look.muted),
                    fontSize = 9.sp
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Applied: " + look.name + "  (" + look.treatment + ")",
            color = TEXT_DIM,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StyleCard(look: StyleLook, applied: Boolean, onPick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CARD_BG)
            .border(
                1.dp,
                if (applied) ACCENT.copy(alpha = 0.75f) else CARD_BORDER,
                RoundedCornerShape(12.dp)
            )
            .pointerInput(look.name) { detectTapGestures { onPick() } }
            .padding(7.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(50.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.verticalGradient(listOf(SAMPLE_SCENE_TOP, SAMPLE_SCENE_BOTTOM)),
                    size = size
                )
                drawSheet(look, width = size.width * 0.9f, height = size.height * 0.56f)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = look.name,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (applied) "Applied" else look.treatment,
            color = if (applied) ACCENT else TEXT_DIM,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Draws one style's sheet, centred, the way the HUD treats it: the palette sets
 * fill, rim and ink, and the surface decides how much of the scene stays visible.
 */
private fun DrawScope.drawSheet(look: StyleLook, width: Float, height: Float) {
    val background = Color(look.background)
    val border = Color(look.border)
    val left = (size.width - width) / 2f
    val top = (size.height - height) / 2f
    val radius = CornerRadius(height * 0.28f, height * 0.28f)
    val corner = left + radius.x
    val body = when (look.surface) {
        // Polyfrosted: cold backdrop frost, then the theme tint over it.
        PolyTheme.Surface.FROSTED -> {
            drawRoundRect(
                Color.White.copy(alpha = 0.16f),
                Offset(left, top),
                Size(width, height),
                radius
            )
            background.copy(alpha = 0.62f)
        }
        // Polyglass: only a thin tint, the rim and the scene carry the sheet.
        PolyTheme.Surface.CLEAR -> background.copy(alpha = 0.28f)
        // Composer: the composer palette on the client's smoked glass.
        PolyTheme.Surface.SMOKED -> {
            drawRoundRect(
                Color(0xFF0B0D12).copy(alpha = 0.45f),
                Offset(left, top),
                Size(width, height),
                radius
            )
            background.copy(alpha = 0.55f)
        }
        // Flat plate: exactly the palette, no treatment.
        PolyTheme.Surface.PLATE -> background
    }
    drawRoundRect(body, Offset(left, top), Size(width, height), radius)
    drawRoundRect(
        border.copy(alpha = 0.85f),
        Offset(left, top),
        Size(width, height),
        radius,
        style = Stroke(1f)
    )
    // Corner accent: makes the rounding of the style readable at thumbnail size.
    drawLine(
        color = Color.White.copy(alpha = 0.20f),
        start = Offset(corner, top + 1f),
        end = Offset(left + width - radius.x, top + 1f),
        strokeWidth = 1f
    )
}

/** The style the HUD currently draws: the global one, or the module style when that is "Default". */
private fun appliedStyleName(): String {
    val global = ClientSettings.appliedModuleStyle()
    return if (global == null || global == "Default") ClientSettings.moduleStyle() else global
}

/**
 * Every card style with the numbers its sheet is drawn from.
 *
 * <p>OneConfig themes come from [PolyTheme] (the same reflection the HUD uses), the
 * client's own styles use their fixed values. A theme that OneConfig cannot resolve
 * still gets a thumbnail from the fallback below, so the gallery never has a hole.</p>
 */
private fun styleLooks(): List<StyleLook> = ClientSettings.CARD_STYLES.map { style ->
    val palette = PolyTheme.colors(style)
    val themeStyle = PolyTheme.isThemeStyle(style)
    val surface = if (themeStyle) PolyTheme.surface(style) else clientSurface(style)
    if (palette != null && palette.size >= 4) {
        StyleLook(
            name = style,
            background = palette[0],
            border = palette[1],
            text = palette[2],
            muted = palette[3],
            surface = surface,
            treatment = treatmentOf(surface)
        )
    } else {
        fallbackLook(style, surface)
    }
}

/** The client's own styles are not OneConfig palettes; their surface comes from the style name. */
private fun clientSurface(style: String): PolyTheme.Surface = when (style) {
    "Clear" -> PolyTheme.Surface.CLEAR
    ClientSettings.STYLE_FROSTED -> PolyTheme.Surface.FROSTED
    "Solid" -> PolyTheme.Surface.PLATE
    else -> PolyTheme.Surface.SMOKED
}

private fun treatmentOf(surface: PolyTheme.Surface): String = when (surface) {
    PolyTheme.Surface.FROSTED -> "frosted"
    PolyTheme.Surface.CLEAR -> "clear glass"
    PolyTheme.Surface.SMOKED -> "smoked glass"
    PolyTheme.Surface.PLATE -> "flat plate"
}

/** Palette for a style whose theme OneConfig did not hand out. */
private fun fallbackLook(style: String, surface: PolyTheme.Surface): StyleLook {
    val (background, border) = when (style) {
        "Clear" -> 0x141A2028.toInt() to 0x59FFFFFF.toInt()
        ClientSettings.STYLE_FROSTED -> 0xEE14171D.toInt() to 0x2EFFFFFF.toInt()
        "Solid" -> 0xEE111216.toInt() to 0x28FFFFFF.toInt()
        else -> 0x59232D32.toInt() to 0x40C4CAD4.toInt()
    }
    return StyleLook(
        name = style,
        background = background,
        border = border,
        text = 0xFFE8ECF2.toInt(),
        muted = 0xFFA7AEBE.toInt(),
        surface = surface,
        treatment = treatmentOf(surface)
    )
}

/** JVM-level factory for the Java side, which registers the page. */
@Suppress("unused")
fun stylesPage(): OneConfigPage = StylesOneConfigPage()
