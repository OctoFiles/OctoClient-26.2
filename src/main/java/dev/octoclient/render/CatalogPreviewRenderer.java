package dev.octoclient.render;

import dev.octoclient.module.cosmetics.CosmeticCatalog;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Draws a catalog cosmetic into a small PNG for the OneConfig cosmetics gallery.
 *
 * <p>None of these cosmetics is a plain rectangle in game, so the raw texture never shows what the
 * cosmetic looks like: wings and bandanas are real meshes with a UV atlas (an atlas reads as
 * noise), capes use the 44x46 cape template whose spare cells and painted frame read as borders.
 * This renderer therefore rasterises what the client actually draws: the authored mesh for wings
 * and bandanas, and the cape atlas' outer face as a cloth quad for capes.</p>
 *
 * <p>It is plain Java (no Minecraft or Compose types) so it can run whenever the gallery is open,
 * and results are cached per entry.</p>
 */
public final class CatalogPreviewRenderer {

    private static final String TEXTURE_ROOT = "/assets/octoclient/textures/cosmetics/";

    /** Rendered above the final size, then box-filtered down for cleaner edges. */
    private static final int SUPERSAMPLE = 2;

    private static final int CACHE_LIMIT = 48;

    private static final Map<String, byte[]> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, byte[]> eldest) {
            return size() > CACHE_LIMIT;
        }
    };

    private CatalogPreviewRenderer() {
    }

    /**
     * A PNG of the wing pair at {@code size} square, or {@code null} when the entry has no usable
     * mesh or texture.
     */
    public static synchronized byte[] wings(CosmeticCatalog.Entry entry, int size) {
        return cached("wings:" + entry.id() + ":" + size, () -> renderWings(entry, size));
    }

    /**
     * A PNG of a cape at {@code size} square: the atlas' outer face drawn as the cloth the client
     * renders, without the template's spare cells and painted frame.
     */
    public static synchronized byte[] capes(CosmeticCatalog.Entry entry, int size) {
        return cached("capes:" + entry.id() + ":" + size, () -> renderCapes(entry, size));
    }

    /**
     * A PNG of a bandana at {@code size} square, rendered from its authored wrap so the band, the
     * knot and the tails show instead of a texture strip clipped onto an invented head.
     */
    public static synchronized byte[] bandanas(CosmeticCatalog.Entry entry, int size) {
        return cached("bandanas:" + entry.id() + ":" + size, () -> renderBandanas(entry, size));
    }

    /** Renders once per entry and size; a {@code null} result is cached as "not previewable". */
    private static byte[] cached(String key, Render render) {
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        byte[] png = render.render();
        CACHE.put(key, png);
        return png;
    }

    private static byte[] renderWings(CosmeticCatalog.Entry entry, int size) {
        float[] triangles = CatalogCosmeticRenderer.previewTriangles(entry);
        Texture texture = triangles == null ? null : texture(entry);
        if (texture == null) {
            return null;
        }
        float[] bounds = bounds(triangles);
        // Wing meshes are authored as one half rooted at x = 0 and mirrored in game, so both
        // directions have to fit in half of the picture.
        float halfSpan = Math.max(Math.abs(bounds[0]), Math.abs(bounds[1]));
        float spanY = bounds[3] - bounds[2];
        if (!(halfSpan > 1e-4f) || !(spanY > 1e-4f)) {
            return null;
        }
        // The cards are wider than they are tall, so the pair is drawn at that shape instead of
        // twice as wide as the box it has to fill.
        int canvasWidth = Math.round(size * 1.4f) * SUPERSAMPLE;
        int canvasHeight = size * SUPERSAMPLE;
        float scale = Math.min(
                canvasWidth * 0.47f / halfSpan,
                canvasHeight * 0.90f / spanY);
        // Mirrored about the spine at x = 0, exactly like the in-game pair.
        return rasterize(triangles, canvasWidth, canvasHeight, scale,
                canvasWidth / 2f, canvasHeight / 2f, 0f, (bounds[2] + bounds[3]) / 2f, 2, texture);
    }

    private static byte[] renderCapes(CosmeticCatalog.Entry entry, int size) {
        float[] uv = CatalogCosmeticRenderer.capeUvRect(entry);
        Texture texture = uv == null ? null : texture(entry);
        if (texture == null) {
            return null;
        }
        float u0 = uv[0];
        float v0 = uv[1];
        float u1 = uv[2];
        float v1 = uv[3];
        float artworkWidth = (u1 - u0) * texture.width();
        float artworkHeight = (v1 - v0) * texture.height();
        if (!(artworkWidth > 1f) || !(artworkHeight > 1f)) {
            return null;
        }
        // The clamp keeps a very wide or very tall design from squeezing the cloth into a sliver.
        float aspect = Math.min(1.45f, Math.max(0.55f, artworkWidth / artworkHeight));
        // Y runs -0.5..0.5, so the quad is exactly as wide as its artwork is.
        float half = 0.5f * aspect;
        // Cape cloth: the shoulders sit a touch narrower than the hem, like the in-game cape.
        float shoulder = half * 0.93f;
        float[] triangles = {
                -shoulder, 0.5f, 0f, u0, v0,
                shoulder, 0.5f, 0f, u1, v0,
                -half, -0.5f, 0f, u0, v1,
                shoulder, 0.5f, 0f, u1, v0,
                half, -0.5f, 0f, u1, v1,
                -half, -0.5f, 0f, u0, v1
        };
        int canvasHeight = size * SUPERSAMPLE;
        int canvasWidth = Math.max(2, Math.round(canvasHeight * aspect));
        float scale = Math.min(canvasWidth * 0.94f / (2f * half), canvasHeight * 0.94f);
        return rasterize(triangles, canvasWidth, canvasHeight, scale,
                canvasWidth / 2f, canvasHeight / 2f, 0f, 0f, 1, texture);
    }

    private static byte[] renderBandanas(CosmeticCatalog.Entry entry, int size) {
        float[] triangles = CatalogCosmeticRenderer.previewTriangles(entry);
        Texture texture = triangles == null ? null : texture(entry);
        if (texture == null) {
            return null;
        }
        float[] bounds = bounds(triangles);
        float spanX = bounds[1] - bounds[0];
        float spanY = bounds[3] - bounds[2];
        if (!(spanX > 1e-4f) || !(spanY > 1e-4f)) {
            return null;
        }
        // A bandana wraps the whole head and hangs a knot, so the card is a little wider than tall.
        int canvasWidth = Math.round(size * 1.15f) * SUPERSAMPLE;
        int canvasHeight = size * SUPERSAMPLE;
        float scale = Math.min(canvasWidth * 0.92f / spanX, canvasHeight * 0.92f / spanY);
        return rasterize(triangles, canvasWidth, canvasHeight, scale,
                canvasWidth / 2f, canvasHeight / 2f,
                (bounds[0] + bounds[1]) / 2f, (bounds[2] + bounds[3]) / 2f, 1, texture);
    }

    /** {@code {minX, maxX, minY, maxY}} of the flat {@code x, y, z, u, v} triangles. */
    private static float[] bounds(float[] triangles) {
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < triangles.length; i += 5) {
            float x = triangles[i];
            float y = triangles[i + 1];
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        return new float[]{minX, maxX, minY, maxY};
    }

    /**
     * Rasterises the triangles from a camera on +Z, {@code passes} times; the second pass mirrors
     * the model across {@code midX}, which is how the one-sided wing meshes become a pair.
     */
    private static byte[] rasterize(float[] triangles, int canvasWidth, int canvasHeight,
                                    float scale, float centerX, float centerY,
                                    float midX, float midY, int passes, Texture texture) {
        if (triangles == null || triangles.length < 15) {
            return null;
        }
        int[] color = new int[canvasWidth * canvasHeight];
        float[] depth = new float[canvasWidth * canvasHeight];
        Arrays.fill(depth, -Float.MAX_VALUE);

        for (int pass = 0; pass < passes; pass++) {
            float mirror = pass == 0 ? 1f : -1f;
            for (int i = 0; i < triangles.length; i += 15) {
                drawTriangle(triangles, i, mirror, scale, centerX, centerY, midX, midY,
                        canvasWidth, canvasHeight, color, depth, texture);
            }
        }
        return encode(color, canvasWidth, canvasHeight);
    }

    private static void drawTriangle(float[] triangles, int offset, float mirror, float scale,
                                     float centerX, float centerY, float midX, float midY,
                                     int canvasWidth, int canvasHeight,
                                     int[] color, float[] depth, Texture texture) {
        float x0 = centerX + (triangles[offset] - midX) * mirror * scale;
        float y0 = centerY - (triangles[offset + 1] - midY) * scale;
        float z0 = triangles[offset + 2];
        float u0 = triangles[offset + 3];
        float v0 = triangles[offset + 4];
        float x1 = centerX + (triangles[offset + 5] - midX) * mirror * scale;
        float y1 = centerY - (triangles[offset + 6] - midY) * scale;
        float z1 = triangles[offset + 7];
        float u1 = triangles[offset + 8];
        float v1 = triangles[offset + 9];
        float x2 = centerX + (triangles[offset + 10] - midX) * mirror * scale;
        float y2 = centerY - (triangles[offset + 11] - midY) * scale;
        float z2 = triangles[offset + 12];
        float u2 = triangles[offset + 13];
        float v2 = triangles[offset + 14];

        float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (Math.abs(area) < 1e-5f) {
            return;
        }
        int minX = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2))));
        int maxX = Math.min(canvasWidth - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        int minY = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2))));
        int maxY = Math.min(canvasHeight - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            int row = y * canvasWidth;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;
                float w0 = ((y1 - y2) * (px - x2) + (x2 - x1) * (py - y2)) / area;
                if (w0 < -1e-4f || w0 > 1f + 1e-4f) {
                    continue;
                }
                float w1 = ((y2 - y0) * (px - x2) + (x0 - x2) * (py - y2)) / area;
                if (w1 < -1e-4f || w0 + w1 > 1f + 1e-4f) {
                    continue;
                }
                float w2 = 1f - w0 - w1;
                int texel = texture.sample(
                        w0 * u0 + w1 * u1 + w2 * u2,
                        w0 * v0 + w1 * v1 + w2 * v2);
                int alpha = texel >>> 24;
                if (alpha < 8) {
                    continue;
                }
                float z = w0 * z0 + w1 * z1 + w2 * z2;
                int index = row + x;
                // Camera sits on +Z, so the largest z is nearest.
                if (z < depth[index]) {
                    continue;
                }
                depth[index] = z;
                color[index] = blend(color[index], texel, alpha);
            }
        }
    }

    /** Source-over blend of a texture sample onto an ARGB pixel. */
    private static int blend(int dst, int src, int alpha) {
        if (dst == 0) {
            return src;
        }
        float a = alpha / 255f;
        int sa = Math.max(alpha, dst >>> 24);
        int sr = (int) (((src >> 16) & 0xFF) * a + ((dst >> 16) & 0xFF) * (1f - a));
        int sg = (int) (((src >> 8) & 0xFF) * a + ((dst >> 8) & 0xFF) * (1f - a));
        int sb = (int) ((src & 0xFF) * a + (dst & 0xFF) * (1f - a));
        return (sa << 24) | (sr << 16) | (sg << 8) | sb;
    }

    /** Box-filters the supersampled buffer down, crops the empty border and encodes a PNG. */
    private static byte[] encode(int[] color, int width, int height) {
        int outWidth = width / SUPERSAMPLE;
        int outHeight = height / SUPERSAMPLE;
        BufferedImage image = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_ARGB);
        int[] out = new int[outWidth * outHeight];
        for (int y = 0; y < outHeight; y++) {
            for (int x = 0; x < outWidth; x++) {
                int a = 0;
                int r = 0;
                int g = 0;
                int b = 0;
                int samples = 0;
                for (int sy = 0; sy < SUPERSAMPLE; sy++) {
                    int row = (y * SUPERSAMPLE + sy) * width + x * SUPERSAMPLE;
                    for (int sx = 0; sx < SUPERSAMPLE; sx++) {
                        int pixel = color[row + sx];
                        int alpha = pixel >>> 24;
                        if (alpha == 0) {
                            continue;
                        }
                        a += alpha;
                        r += ((pixel >> 16) & 0xFF) * alpha;
                        g += ((pixel >> 8) & 0xFF) * alpha;
                        b += (pixel & 0xFF) * alpha;
                        samples++;
                    }
                }
                if (samples == 0 || a == 0) {
                    out[y * outWidth + x] = 0;
                    continue;
                }
                out[y * outWidth + x] = ((a / samples) << 24)
                        | ((r / a) << 16) | ((g / a) << 8) | (b / a);
            }
        }
        image.setRGB(0, 0, outWidth, outHeight, out, 0, outWidth);
        image = crop(image);
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException exception) {
            return null;
        }
    }

    /**
     * Trims the transparent border around the drawn cosmetic, so the card can scale it up instead
     * of fitting an almost empty canvas.
     */
    private static BufferedImage crop(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int minX = width;
        int minY = height;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((image.getRGB(x, y) >>> 24) < 8) {
                    continue;
                }
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (maxX < minX || maxY < minY) {
            return image;
        }
        int margin = Math.max(1, Math.round(Math.max(maxX - minX, maxY - minY) * 0.02f));
        int left = Math.max(0, minX - margin);
        int top = Math.max(0, minY - margin);
        int right = Math.min(width - 1, maxX + margin);
        int bottom = Math.min(height - 1, maxY + margin);
        return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    private static Texture texture(CosmeticCatalog.Entry entry) {
        String resource = TEXTURE_ROOT + entry.texturePath();
        try (InputStream stream = CatalogPreviewRenderer.class.getResourceAsStream(resource)) {
            if (stream == null) {
                return null;
            }
            BufferedImage image = ImageIO.read(stream);
            if (image == null || image.getWidth() == 0 || image.getHeight() == 0) {
                return null;
            }
            int width = image.getWidth();
            int height = image.getHeight();
            int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
            if (entry.flipUVs()) {
                int[] flipped = new int[pixels.length];
                for (int y = 0; y < height; y++) {
                    System.arraycopy(pixels, y * width, flipped, (height - 1 - y) * width, width);
                }
                pixels = flipped;
            }
            return new Texture(width, height, pixels);
        } catch (IOException exception) {
            return null;
        }
    }

    private record Texture(int width, int height, int[] pixels) {
        private int sample(float u, float v) {
            int x = Math.round(u * (width - 1));
            // Minecraft UVs count v down from the top, the same convention the renderer feeds
            // into setUv, so the coordinate is used as-is (rows are pre-flipped for flipUVs).
            int y = Math.round(v * (height - 1));
            x = Math.max(0, Math.min(width - 1, x));
            y = Math.max(0, Math.min(height - 1, y));
            return pixels[y * width + x];
        }
    }

    /** One preview render, run at most once per entry and size. */
    private interface Render {
        byte[] render();
    }
}
