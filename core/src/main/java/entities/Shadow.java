package entities;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * The soft dark oval drawn under the player's feet.
 * We draw the picture in code (pixel by pixel), so we need no image file.
 */
public final class Shadow {
    private static Texture tex; // made the first time draw() is called

    /** Utility class; do not instantiate. */
    private Shadow() {
    }

    /** Draws a 64 x 64 black circle that is darkest in the middle and fades out to the edge. */
    private static void create() {
        int size = 64;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float c = size / 2f; // center
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                float dx = px + 0.5f - c;
                float dy = py + 0.5f - c;
                // 0 in the center, 1 on the edge of the circle
                float distance = (dx * dx + dy * dy) / (c * c);
                // How dark this pixel is: at most 45%, and 0 outside the circle.
                float alpha = Math.max(0f, 1f - distance) * 0.45f;
                // Black pixel with only the alpha fading out to the edge.
                pm.setColor(0f, 0f, 0f, alpha);
                pm.drawPixel(px, py);
            }
        }
        tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); // smooth, not pixelated
        pm.dispose();
    }

    /**
     * Draws the soft oval shadow centered at {@code (cx, cy)}, lazily generating
     * the texture on the first call.
     *
     * @param batch active sprite batch
     * @param cx    center x-coordinate in world pixels
     * @param cy    center y-coordinate in world pixels
     * @param w     drawn shadow width in pixels
     * @param h     drawn shadow height in pixels
     */
    public static void draw(SpriteBatch batch, float cx, float cy, float w, float h) {
        if (tex == null) create();
        batch.draw(tex, cx - w / 2f, cy - h / 2f, w, h);
    }

    /** Disposes the shared procedural shadow texture if it has been created. */
    public static void dispose() {
        if (tex != null) {
            tex.dispose();
            tex = null;
        }
    }
}
