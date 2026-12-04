package entities;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Draws the spike traps. trap_spikes.png has 4 pictures of 32 x 32 next to
 * each other, from spikes down (0) to spikes fully up (3).
 *
 * @author Zarifa
 */
public class TrapRenderer {
    private final Texture sheet = new Texture("trap_spikes.png");
    // split() cuts the image into 32 x 32 pieces; [0] is the first (and only) row.
    private final TextureRegion[] frames = TextureRegion.split(sheet, 32, 32)[0];

    public void draw(SpriteBatch batch, Iterable<Trap> traps) {
        for (Trap trap : traps) {
            int frame = trap.frameIndex();
            if (frame < 0) continue; // hidden trap, draw nothing

            batch.draw(frames[frame], trap.getX(), trap.getY(), trap.getWidth(), trap.getHeight());
        }
    }

    public void dispose() {
        sheet.dispose();
    }
}
