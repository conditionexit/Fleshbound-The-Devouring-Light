package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.ArrayList;
import java.util.List;

/**
 * The character the player controls with W, A, S, D or the arrow keys.
 * Holding Shift makes it sprint.
 * It walks, plays footstep sounds, has lives and blinks after getting hit.
 */
public class Player extends GameObject {
    /** Width of the player sprite on screen, in pixels. */
    public static final float W = 32f;
    /** Height of the player sprite on screen, in pixels. */
    public static final float H = 66f;
    static final float SPEED = 250f; // pixels per second
    static final float SPRINT_MULTIPLIER = 1.5f; // how much faster we go while Shift is held

    // The hitbox is a small box around the feet, measured from the bottom-left of the picture.
    // Only the feet collide, so the head can overlap the wall above (it is a top-down game).
    static final float HITBOX_OFFSET_X = 6f, HITBOX_WIDTH = 20f;
    static final float HITBOX_OFFSET_Y = 6f, HITBOX_HEIGHT = 14f;

    /** Starting and maximum number of player lives. */
    public static final int MAX_LIVES = 5;

    private static final float BOOST_MULTIPLIER = 1.8f;
    private static final float BOOST_DURATION = 5f;
    private float boostTimeLeft = 0f;

    private final Maze maze;

    private int lives = MAX_LIVES;
    private float hitCooldown = 0f; // seconds left where enemies cannot hurt us

    // One walking animation per direction: 0 down, 1 left, 2 right, 3 up.
    private final Texture walkSheet;
    private final List<Animation<TextureRegion>> walk;
    private int dir = 0;          // which direction we are facing
    private float stateTime;      // how long we have been walking, picks the animation frame
    private boolean moving;

    private final Sound stepSound;
    private long stepId = -1;     // id of the playing footstep loop (-1 when stopped)
    private float sfxVolume = 1f; // from the settings, 0 to 1

    /**
     * Creates the player, loads the walk sprite sheet and footstep SFX, and
     * places the player at the level's spawn point.
     *
     * @param maze active level maze used for spawn position and wall collision
     */
    public Player(Maze maze) {
        super(0f, 0f, W, H);
        this.maze = maze;

        // Rows in rekindled_walk.png are down, left, right, up (4 frames of 111x222 each).
        walkSheet = new Texture("rekindled_walk.png");
        walkSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        walk = loadWalkAnimations(walkSheet, 111, 222, 0);

        stepSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/StepSound.ogg"));

        respawn();
    }

    /**
     * Slices a 4x4 walk sprite sheet (rows: down, left, right, up) into four
     * looping libGDX animations.
     *
     * @param sheet  sprite sheet texture
     * @param frameW width of one frame in pixels
     * @param frameH height of one frame in pixels
     * @param margin outer pixel margin before the first frame
     * @return list of 4 directional animations ordered down, left, right, up
     */
    static List<Animation<TextureRegion>> loadWalkAnimations(Texture sheet, int frameW, int frameH, int margin) {
        List<Animation<TextureRegion>> animations = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            Array<TextureRegion> frames = new Array<>();
            for (int col = 0; col < 4; col++) {
                frames.add(new TextureRegion(sheet, margin + col * frameW, margin + row * frameH, frameW, frameH));
            }
            animations.add(new Animation<>(0.12f, frames, Animation.PlayMode.LOOP));
        }
        return animations;
    }

    /** Moves the player to the spawn point of the map. */
    public void respawn() {
        // The spawn point is where the feet should be, so we center the picture on it.
        x = maze.playerSpawn.x - W / 2;
        y = maze.playerSpawn.y;
    }

    /**
     * Called every frame: reads the keyboard, moves the player and
     * updates the animation and footstep sound.
     *
     * @param dt seconds since the last frame
     */
    public void update(float dt) {
        hitCooldown = Math.max(0f, hitCooldown - dt);
        boostTimeLeft = Math.max(0f, boostTimeLeft - dt);

        boolean up = Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP);
        boolean down = Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN);
        boolean left = Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT);
        boolean right = Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT);

        boolean sprinting = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        float multiplier = sprinting ? SPRINT_MULTIPLIER : 1f;
        if (isSpeedBoosted()) multiplier *= BOOST_MULTIPLIER;

        // Direction we want to go, for example (1, 1) means up-right.
        float dx = 0;
        float dy = 0;
        if (up) dy++;
        if (down) dy--;
        if (left) dx--;
        if (right) dx++;
        moving = dx != 0 || dy != 0;

        if (up) dir = 3;
        else if (down) dir = 0;
        else if (left) dir = 1;
        else if (right) dir = 2;

        // Walking time picks the animation frame. When we stop, go back to frame 0 (standing).
        if (moving) {
            stateTime += dt * multiplier; // legs move faster when sprinting
        } else {
            stateTime = 0;
        }

        updateStepSound();

        Vector2 move = Movement.scaleDirection(dx, dy, SPEED * multiplier * dt);
        Vector2 next = Movement.moveWithSlide(x, y, move.x, move.y, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;
    }

    /** Starts the footstep loop when we start walking and stops it when we stop. */
    private void updateStepSound() {
        if (moving && stepId == -1) {
            stepId = stepSound.loop(0.14f * sfxVolume);
        } else if (!moving && stepId != -1) {
            stepSound.stop(stepId);
            stepId = -1;
        }
    }

    /**
     * Restores the player's position and remaining lives from saved progress,
     * clamped to {@code [1, MAX_LIVES]}.
     *
     * @param x     saved bottom-left x-coordinate in world pixels
     * @param y     saved bottom-left y-coordinate in world pixels
     * @param lives saved life count
     */
    void restore(float x, float y, int lives) {
        this.x = x;
        this.y = y;
        this.lives = Math.max(1, Math.min(lives, MAX_LIVES));
    }

    /**
     * Draws the player's drop shadow and current walk frame, applying blink
     * transparency during invulnerability and a cyan tint while speed-boosted.
     *
     * @param batch active sprite batch
     */
    public void draw(SpriteBatch batch) {
        Shadow.draw(batch, x + W / 2f, y + HITBOX_OFFSET_Y + 2f, 26f, 10f);

        // While hitCooldown is running, switch between see-through and normal every 0.15 seconds.
        boolean blinking = hitCooldown > 0 && (int) (hitCooldown / 0.15f) % 2 == 0;
        if (blinking) {
            batch.setColor(1f, 1f, 1f, 0.35f); // 35% visible
        } else if (isSpeedBoosted()) {
            batch.setColor(0.6f, 1f, 1f, 1f);
        }

        batch.draw(walk.get(dir).getKeyFrame(stateTime), x, y, W, H);

        batch.setColor(1f, 1f, 1f, 1f); // back to normal so other things are not see-through
    }

    /**
     * Returns the bottom-left x-coordinate of the player's feet hitbox.
     *
     * @return feet hitbox x-coordinate in world pixels
     */
    public float feetX() { return x + HITBOX_OFFSET_X; }

    /**
     * Returns the bottom-left y-coordinate of the player's feet hitbox.
     *
     * @return feet hitbox y-coordinate in world pixels
     */
    public float feetY() { return y + HITBOX_OFFSET_Y; }

    /**
     * Returns the tile row containing the player's feet, used by
     * {@link GameScreen} to depth-sort the player against walls.
     *
     * @return 0-based tile row index
     */
    public int feetRow() {
        return (int) (feetY() / maze.tileHeight());
    }

    /**
     * Checks whether the player's feet hitbox overlaps another game object.
     *
     * @param other object to test against
     * @return {@code true} if the feet hitbox intersects {@code other}
     */
    public boolean hitsFeet(GameObject other) {
        return other.overlaps(feetX(), feetY(), HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /**
     * Checks whether the player's feet hitbox overlaps the given rectangle.
     *
     * @param rect world-space rectangle to test against
     * @return {@code true} if the feet hitbox intersects {@code rect}
     */
    public boolean hitsFeet(Rectangle rect) {
        return feetX() < rect.x + rect.width && feetX() + HITBOX_WIDTH > rect.x
            && feetY() < rect.y + rect.height && feetY() + HITBOX_HEIGHT > rect.y;
    }

    /**
     * Checks whether the player's feet hitbox would be clear of walls at {@code (px, py)}.
     *
     * @param px candidate sprite bottom-left x-coordinate
     * @param py candidate sprite bottom-left y-coordinate
     * @return {@code true} if no wall overlaps the feet hitbox there
     */
    private boolean free(float px, float py) {
        return maze.isAreaFree(px + HITBOX_OFFSET_X, py + HITBOX_OFFSET_Y, HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /**
     * Deducts one life and starts a 2-second invulnerability cooldown unless the
     * player is already invulnerable.
     *
     * @return {@code true} if damage was applied, {@code false} if ignored due to cooldown
     */
    public boolean takeDamage() {
        if (hitCooldown > 0) return false;
        lives--;
        hitCooldown = 2f;
        return true;
    }

    /**
     * Updates the footstep SFX volume, including any currently looping step sound.
     *
     * @param volume effective SFX volume in {@code [0, 1]}
     */
    void setSfxVolume(float volume) {
        sfxVolume = volume;
        if (stepId != -1) stepSound.setVolume(stepId, 0.14f * sfxVolume);
    }

    /** Stops the looping footstep sound (for example when pausing or leaving the level). */
    void stopFootsteps() {
        moving = false;
        updateStepSound();
    }

    /** Restores one life, capped at {@link #MAX_LIVES}. */
    public void heal() {
        lives = Math.min(lives + 1, MAX_LIVES);
    }

    /** Activates or refreshes the temporary speed-boost effect for 5 seconds. */
    public void applySpeedBoost() {
        boostTimeLeft = BOOST_DURATION;
    }

    /**
     * Returns whether the temporary speed-boost effect is currently active.
     *
     * @return {@code true} while speed-boost time remains
     */
    public boolean isSpeedBoosted() {
        return boostTimeLeft > 0f;
    }

    /**
     * Returns whether the player has lost all lives.
     *
     * @return {@code true} if {@code lives <= 0}
     */
    public boolean isDead() {
        return lives <= 0;
    }

    /**
     * Returns the player's current remaining life count.
     *
     * @return remaining lives (0 to {@link #MAX_LIVES})
     */
    public int getLives() {
        return lives;
    }

    /** Frees the player walk sprite sheet and footstep sound from native memory. */
    public void dispose() {
        walkSheet.dispose();
        stepSound.dispose();
    }
}
