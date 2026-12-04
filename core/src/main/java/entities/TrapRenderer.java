package entities;

/**
 * Draws the current spike frame for each visible trap.
 * Hidden traps return a frame index of -1 and are skipped.
 *
 * @author Zarifa
 */

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class TrapRenderer {
    private final Texture sheet = new Texture("trap_spikes.png");
    private final TextureRegion[] frames = TextureRegion.split(sheet, 32, 32)[0];

    public void draw(SpriteBatch batch, Iterable<Trap> traps) {
        for (Trap trap : traps) {
            int frame = trap.frameIndex();
            if (frame < 0) continue;

            batch.draw(frames[frame], trap.getX(), trap.getY(),
                trap.getWidth(), trap.getHeight());
        }
    }

    public void dispose() {
        sheet.dispose();
    }
}
