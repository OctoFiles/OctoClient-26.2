@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.cosmetics.Cape
import dev.octoclient.module.cosmetics.CatalogCosmetic
import dev.octoclient.module.cosmetics.CosmeticKind
import dev.octoclient.module.cosmetics.CosmeticPart
import dev.octoclient.render.CatalogPreviewRenderer
import net.minecraft.resources.Identifier
import org.polyfrost.compose.composables.ImageState
import org.polyfrost.compose.composables.rememberImage
import org.polyfrost.compose.render.ImageSource
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.SearchField
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

private val CARD_BG = Color(0xFF2B2D3A)
private val CARD_BORDER = Color(0x1FFFFFFF)
private val PREVIEW_BG = Color(0xFF3B3E4C)
private val TRACK_OFF = Color(0xFF4A4D5C)
private val ACCENT = Color(0xFFC4A6FF)
private val CHIP_BG = Color(0xFF343749)
private val CHIP_HOVER = Color(0xFF42465C)
private val TEXT_DIM = Color(0xFF9AA0B4)
private val ICON_COLOR = Color(0xFF8E93A6)

/** Pixel size the rendered wing previews are drawn at. */
private const val PREVIEW_PIXELS = 256

/** How many cards fit side by side. */
private const val COLUMNS = 6

/** The plain head that headwear is shown on: no player skin, just a shape. */
private val BODY_HEAD = Color(0xFFC9C5BC)
private val HEAD_EYE = Color(0xFF3A3F4C)

/**
 * The Cosmetics entry of the OneConfig navigation sidebar. It is a page of its own instead of a
 * category of the client config, so the cosmetics can be shown as a card gallery with a preview,
 * a name and a switch, the way the reference client lists them.
 */
@OptIn(ExperimentalOneConfigUiApi::class)
class CosmeticsOneConfigPage : OneConfigPage(
    "octoclient:cosmetics",
    PageText.Companion.translatable("octoclient.page.cosmetics", "Cosmetics"),
    "star",
    PageGroup.MODS_AND_OPTIONS
) {
    override val order: Int = 1

    @Composable
    override fun Content() {
        CosmeticsGallery()
    }
}

/** Session memory of the gallery's sub-tab and query, so leaving the page keeps them. */
private object CosmeticGalleryState {
    var filter: CosmeticKind? = null
    var search: String = ""
}

/** The cosmetics gallery: kind filters, the cards and a preview of the hovered cosmetic. */
@Composable
fun CosmeticsGallery() {
    val cosmetics = remember { cosmeticsByKind() }
    val kinds = remember(cosmetics) { cosmeticKinds(cosmetics) }
    var filter by remember { mutableStateOf(CosmeticGalleryState.filter) }
    var search by remember { mutableStateOf(CosmeticGalleryState.search) }
    // Toggling one cosmetic disables its siblings, so every card has to recompose.
    var version by remember { mutableIntStateOf(0) }

    val shown = cosmetics.filter {
        (filter == null || kindOf(it) == filter) && matchesSearch(it, search)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        SearchField(
            query = search,
            onQueryChange = {
                search = it
                CosmeticGalleryState.search = it
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = "Search cosmetics"
        )
        Spacer(Modifier.height(8.dp))
        KindFilterRow(kinds, filter) {
            filter = it
            CosmeticGalleryState.filter = it
        }
        Spacer(Modifier.height(10.dp))
        if (shown.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No cosmetics match",
                    color = TEXT_DIM,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shown) { module ->
                    CosmeticCard(module, version, onChanged = { version++ })
                }
            }
        }
    }
}

/** The kind chips above the cards: "All" plus every kind the catalog actually has. */
@Composable
private fun KindFilterRow(
    kinds: List<CosmeticKind>,
    selected: CosmeticKind?,
    onSelect: (CosmeticKind?) -> Unit
) {
    val options = remember(kinds) { listOf<CosmeticKind?>(null) + kinds }
    // A plain, non-lazy row: every chip keeps its own click handler and nothing is recycled.
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { kind ->
            Chip(kind?.title ?: "All", kind == selected) { onSelect(kind) }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                when {
                    selected -> ACCENT
                    isHovered -> CHIP_HOVER
                    else -> CHIP_BG
                }
            )
            .hoverable(interaction)
            // Own tap handling: the chip reacts to press and release itself, without relying on
            // the click indication or a lazily recycled row.
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF1F2130) else TEXT_DIM,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun CosmeticCard(
    module: Module,
    version: Int,
    onChanged: () -> Unit
) {
    @Suppress("UNUSED_VARIABLE")
    val changed = version
    val enabled = module.isEnabled
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(14.dp))
            .background(CARD_BG)
            .border(
                1.dp,
                if (enabled) ACCENT.copy(alpha = 0.55f) else CARD_BORDER,
                RoundedCornerShape(14.dp)
            )
            .clickable {
                module.toggle()
                onChanged()
            }
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(PREVIEW_BG),
            contentAlignment = Alignment.Center
        ) {
            CosmeticArtwork(module, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = cosmeticName(module),
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = wearLabel(module),
            color = TEXT_DIM,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (enabled) "On" else "Off",
                color = TEXT_DIM,
                fontSize = 10.sp
            )
            Spacer(Modifier.weight(1f))
            // Opens the client's inspector for this cosmetic, where the per-item
            // Height Offset (and every other cosmetic setting) lives.
            Text(
                text = "Edit",
                color = ACCENT,
                fontSize = 10.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        net.minecraft.client.Minecraft.getInstance().setScreenAndShow(
                            dev.octoclient.ui.DashboardScreen.forModule(module.name)
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(Modifier.width(6.dp))
            Switch(enabled)
        }
    }
}

/** The small rounded switch at the right end of a card footer. */
@Composable
private fun Switch(enabled: Boolean) {
    Box(
        modifier = Modifier
            .width(24.dp)
            .height(13.dp)
            .clip(CircleShape)
            .background(if (enabled) ACCENT else TRACK_OFF),
        contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(2.dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * The artwork of a cosmetic: capes, wings and bandanas as the shapes the client draws, headwear on
 * a head, everything else as its own picture.
 */
@Composable
private fun CosmeticArtwork(module: Module, modifier: Modifier) {
    val bitmap = rememberPreview(module)
    val kind = kindOf(module)
    if (bitmap == null) {
        Placeholder()
        return
    }
    when (kind) {
        // The cape's cloth from its atlas cell, so the card shows a cape instead of the sheet.
        CosmeticKind.CAPE -> Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.padding(6.dp),
            contentScale = ContentScale.Fit
        )
        // Wings with an authored mesh are rendered from that mesh (already a mirrored pair),
        // wings without one are texture halves and get mirrored here.
        CosmeticKind.WINGS -> if (isModelWing(module)) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = modifier.padding(4.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            WingArtwork(bitmap, modifier.padding(4.dp))
        }
        // A bandana with an authored wrap is rendered from that mesh (band, knot and tails); one
        // without a model still falls back to the head, which is better than a texture strip.
        CosmeticKind.BANDANA -> if (isModelBandana(module)) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = modifier.padding(6.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Canvas(modifier) { drawHead(bitmap, bandana = true) }
        }
        CosmeticKind.HAT -> Canvas(modifier) { drawHead(bitmap, bandana = false) }
        else -> Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.padding(12.dp),
            contentScale = ContentScale.Fit
        )
    }
}

/**
 * The wings as a wing pair. Every wing texture holds only ONE half of the pair - that is how the
 * in-game wings are built too ("one-sided half-meshes ... mirrored across X"). So the artwork is
 * cropped to what it really contains, drawn once right of the middle and mirrored to the left:
 * the preview shows exactly the texture the client renders, not an invented silhouette.
 */
@Composable
private fun WingArtwork(bitmap: ImageBitmap, modifier: Modifier) {
    val crop = remember(bitmap) { opaqueBounds(bitmap) }
    Canvas(modifier) {
        val pad = minOf(size.width, size.height) * 0.05f
        val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val usableHeight = (size.height - pad * 2f).coerceAtLeast(1f)
        val aspect = (crop.width / crop.height).coerceAtLeast(0.01f)
        var height = usableHeight
        var width = height * aspect
        var gap = height * 0.04f
        // Both halves plus the gap at the spine have to fit the card.
        val span = width * 2f + gap
        if (span > usableWidth) {
            val scale = usableWidth / span
            width *= scale
            height *= scale
            gap *= scale
        }
        val halfHeight = size.height / 2f
        val left = size.width / 2f + gap / 2f
        val top = halfHeight - height / 2f
        val srcOffset = IntOffset(crop.left.roundToInt(), crop.top.roundToInt())
        val srcSize = IntSize(
            crop.width.roundToInt().coerceAtLeast(1),
            crop.height.roundToInt().coerceAtLeast(1)
        )
        val dstOffset = IntOffset(left.roundToInt(), top.roundToInt())
        val dstSize = IntSize(
            width.roundToInt().coerceAtLeast(1),
            height.roundToInt().coerceAtLeast(1)
        )
        drawImage(
            image = bitmap,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = dstOffset,
            dstSize = dstSize,
            filterQuality = FilterQuality.Medium
        )
        // The other half is the same artwork mirrored across the spine, as in game.
        scale(scaleX = -1f, scaleY = 1f, pivot = center) {
            drawImage(
                image = bitmap,
                srcOffset = srcOffset,
                srcSize = srcSize,
                dstOffset = dstOffset,
                dstSize = dstSize,
                filterQuality = FilterQuality.Medium
            )
        }
    }
}

/** The part of an image that is not transparent, in pixels. */
private fun opaqueBounds(bitmap: ImageBitmap): Rect {
    val pixels = bitmap.toPixelMap()
    val step = if (bitmap.width > 256 || bitmap.height > 256) 2 else 1
    var minX = bitmap.width
    var minY = bitmap.height
    var maxX = -1
    var maxY = -1
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            if (pixels[x, y].alpha > 0.5f) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
            x += step
        }
        y += step
    }
    if (maxX < 0) {
        return Rect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
    }
    return Rect(minX.toFloat(), minY.toFloat(), (maxX + 1).toFloat(), (maxY + 1).toFloat())
}

@Composable
private fun Placeholder() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(26.dp)) {
            drawRoundRect(
                color = ICON_COLOR,
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 2f)
            )
            drawLine(
                color = ICON_COLOR,
                start = Offset(3f, size.height - 3f),
                end = Offset(size.width - 3f, 3f),
                strokeWidth = 2f
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = "No Image", color = ICON_COLOR, fontSize = 10.sp)
    }
}

/** A head wearing the hat or the bandana. */
private fun DrawScope.drawHead(bitmap: ImageBitmap, bandana: Boolean) {
    val side = minOf(size.width, size.height) * 0.66f
    val left = (size.width - side) / 2f
    val top = (size.height - side) / 2f
    val head = Rect(left, top, left + side, top + side)
    // A plain head, no skin artwork: just the shape the headwear sits on.
    drawRoundRect(BODY_HEAD, head.topLeft, head.size, CornerRadius(side * 0.10f))
    drawRoundRect(
        HEAD_EYE,
        Offset(head.left + side * 0.26f, head.top + side * 0.44f),
        Size(side * 0.10f, side * 0.10f),
        CornerRadius(2f)
    )
    drawRoundRect(
        HEAD_EYE,
        Offset(head.left + side * 0.64f, head.top + side * 0.44f),
        Size(side * 0.10f, side * 0.10f),
        CornerRadius(2f)
    )
    val source = headSource(bitmap)
    if (bandana) {
        drawArtwork(
            bitmap,
            roundedPath(
                Rect(
                    head.left - side * 0.02f,
                    head.top + side * 0.10f,
                    head.right + side * 0.02f,
                    head.top + side * 0.32f
                ),
                side * 0.06f
            ),
            source
        )
        val knotX = head.right - side * 0.03f
        val knotY = head.top + side * 0.14f
        val knot = side * 0.12f
        drawArtwork(
            bitmap,
            roundedPath(Rect(knotX, knotY, knotX + knot, knotY + knot), side * 0.05f),
            source
        )
        drawArtwork(
            bitmap,
            Path().apply {
                moveTo(knotX + knot * 0.4f, knotY + knot * 0.7f)
                lineTo(knotX + knot * 1.9f, knotY + knot * 2.4f)
                lineTo(knotX + knot * 0.7f, knotY + knot * 2.2f)
                close()
            },
            source
        )
        return
    }
    // Hat: a crown above the forehead and a brim resting on the head.
    drawArtwork(
        bitmap,
        roundedPath(
            Rect(
                head.left + side * 0.10f,
                head.top - side * 0.42f,
                head.right - side * 0.10f,
                head.top + side * 0.20f
            ),
            side * 0.09f
        ),
        source
    )
    drawArtwork(
        bitmap,
        roundedPath(
            Rect(
                head.left - side * 0.18f,
                head.top + side * 0.14f,
                head.right + side * 0.18f,
                head.top + side * 0.34f
            ),
            side * 0.09f
        ),
        source
    )
}

private fun roundedPath(r: Rect, radius: Float): Path = Path().apply {
    addRoundRect(RoundRect(r, CornerRadius(radius, radius)))
}

/** Draws a texture inside [shape] and outlines it, so the artwork follows the silhouette. */
private fun DrawScope.drawArtwork(bitmap: ImageBitmap, shape: Path, source: Face? = null) {
    val bounds = shape.getBounds()
    val src = source ?: Face(0, 0, bitmap.width, bitmap.height)
    clipPath(shape) {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(src.left, src.top),
            srcSize = IntSize(src.width, src.height),
            dstOffset = IntOffset(bounds.left.toInt(), bounds.top.toInt()),
            dstSize = IntSize(
                bounds.width.toInt().coerceAtLeast(1),
                bounds.height.toInt().coerceAtLeast(1)
            ),
            filterQuality = FilterQuality.Medium
        )
    }
    drawPath(shape, color = Color(0x33FFFFFF), style = Stroke(width = 1.2f))
}

private data class Face(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * Headwear textures are often whole skin sheets; sampling the sheet's head area keeps the headwear
 * looking like a hat instead of a squeezed sheet.
 */
private fun headSource(bitmap: ImageBitmap): Face = when {
    bitmap.width % 64 == 0 && bitmap.height % 64 == 0 -> Face(40, 8, 8, 8)
    bitmap.width % 32 == 0 && bitmap.height % 32 == 0 -> Face(8, 8, 8, 8)
    else -> Face(0, 0, bitmap.width, bitmap.height)
}

@Composable
private fun rememberPreview(module: Module): ImageBitmap? {
    val bytes = remember(module) { previewBytes(module) } ?: return null
    val state = rememberImage(ImageSource.Bytes(bytes, "octoclient-cosmetic-" + cosmeticName(module)))
    return (state as? ImageState.Loaded)?.image
}

/** True when the wing comes with a model, so its preview is a rendered mesh. */
private fun isModelWing(module: Module): Boolean =
    (module as? CatalogCosmetic)?.entry()?.modelPaths()?.isNotEmpty() == true

/** True when the bandana comes with an authored wrap, so its preview is a rendered mesh. */
private fun isModelBandana(module: Module): Boolean =
    (module as? CatalogCosmetic)?.entry()?.modelPaths()?.isNotEmpty() == true

/**
 * Reads a cosmetic preview: rendered for wings, capes and modeled bandanas, the bundled texture
 * otherwise.
 */
private fun previewBytes(module: Module): ByteArray? {
    if (module is CatalogCosmetic) {
        val entry = module.entry()
        when (kindOf(module)) {
            CosmeticKind.WINGS -> CatalogPreviewRenderer.wings(entry, PREVIEW_PIXELS)?.let { return it }
            CosmeticKind.CAPE -> CatalogPreviewRenderer.capes(entry, PREVIEW_PIXELS)?.let { return it }
            CosmeticKind.BANDANA -> if (entry.modelPaths().isNotEmpty()) {
                CatalogPreviewRenderer.bandanas(entry, PREVIEW_PIXELS)?.let { return it }
            }
            else -> Unit
        }
    }
    val texture = textureOf(module) ?: return null
    val path = "assets/" + texture.namespace + "/" + texture.path
    return try {
        CosmeticsOneConfigPage::class.java.classLoader?.getResourceAsStream(path)
            ?.use { stream -> stream.readBytes() }
    } catch (ignored: Throwable) {
        null
    }
}

private fun textureOf(module: Module): Identifier? = when (module) {
    is CatalogCosmetic -> module.entry().texture()
    is Cape -> module.texture()
    else -> null
}

private fun kindOf(module: Module): CosmeticKind? = (module as? CosmeticPart)?.kind()

/** Catalog entries are named "CAPE: Galaxy (#12)"; the card wants just "Galaxy". */
private fun cosmeticName(module: Module): String =
    (module as? CatalogCosmetic)?.entry()?.name ?: module.name

private fun wearLabel(module: Module): String {
    val noun = (module as? CatalogCosmetic)?.entry()?.type?.lowercase()
        ?: kindOf(module)?.title?.lowercase()?.removeSuffix("s")
        ?: "cosmetic"
    return "Wear this $noun"
}

/** True when a cosmetic's name, kind or type contains what was typed into the search field. */
private fun matchesSearch(module: Module, query: String): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return true
    val entry = (module as? CatalogCosmetic)?.entry()
    val haystack = buildString {
        append(cosmeticName(module)).append(' ')
        append(kindOf(module)?.title ?: "")
        entry?.type?.let { append(' ').append(it) }
    }.lowercase()
    return haystack.contains(needle)
}

/** The kinds the catalog has, in the order the enum lists them. */
private fun cosmeticKinds(cosmetics: List<Module>): List<CosmeticKind> {
    val present = cosmetics.mapNotNull { kindOf(it) }.toSet()
    return CosmeticKind.entries.filter { present.contains(it) }
}

/** Dev-only: {@code -PcosmeticKind=WINGS} limits the gallery so one kind can be captured. */
private val KIND_FILTER = System.getProperty("octoclient.cosmeticKind")?.uppercase()

/** Cosmetics grouped the way the reference lists them: capes, bandanas, wings, hats, ... */
private fun cosmeticsByKind(): List<Module> {
    val order = CosmeticKind.entries
    return ModuleManager.get().getByCategory(ModuleCategory.COSMETICS)
        .filter { module ->
            KIND_FILTER == null || kindOf(module)?.name == KIND_FILTER
        }
        .sortedWith(
            compareBy<Module>(
                { order.indexOf(kindOf(it)) },
                { cosmeticName(it).lowercase() }
            )
        )
}

/** JVM-level factory for the Java side, which registers the page. */
@Suppress("unused")
fun cosmeticsPage(): OneConfigPage = CosmeticsOneConfigPage()
