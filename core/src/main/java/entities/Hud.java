package entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;

/**
 * Draws the hearts and the key icon in the top-left corner.
 * It has its own camera that never moves, so the HUD stays still while the map scrolls.
 */
public class Hud {
    private static final float SIZE = 24f, GAP = 4f, PAD = 10f; // icon size, space between icons, space from the edge

    private final OrthographicCamera cam = new OrthographicCamera();
    private final Texture heartTex;
    private final Texture keyTex; // owned by GameScreen, so we do not dispose it here
    private final BitmapFont font = new BitmapFont();

    public Hud(float viewW, float viewH, Texture keyTexture) {
        cam.setToOrtho(false, viewW, viewH); // (0,0) is the bottom-left of the screen
        heartTex = new Texture("heart.png");
        heartTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        keyTex = keyTexture;
    }

    /** Draws one heart per life (lost lives are faded) and the key if we have it. */
    public void draw(SpriteBatch batch, int lives, int maxLives, boolean hasKey, String levelText, String timeText) {
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        float y = cam.viewportHeight - SIZE - PAD;    // top-left corner
        for (int i = 0; i < maxLives; i++) {
            batch.setColor(1, 1, 1, i < lives ? 1f : 0.25f);
            batch.draw(heartTex, PAD + i * (SIZE + GAP), y, SIZE, SIZE);
        }
        if (hasKey) {
            batch.setColor(Color.WHITE);
            batch.draw(keyTex, PAD, y - SIZE - GAP, SIZE, SIZE);
        }

        // Level indicator, right-aligned in the top-right corner
        font.setColor(Color.WHITE);
        drawRight(batch, levelText, cam.viewportHeight - PAD);

        // Run timer, right-aligned under the level indicator
        drawRight(batch, timeText, cam.viewportHeight - PAD - 20);

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void drawRight(SpriteBatch batch, String text, float y) {
        font.draw(batch, text, 0, y, cam.viewportWidth - PAD, Align.right, false);
    }

    public void dispose() {
        font.dispose();
        heartTex.dispose();
    }
}
