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
    // Size of the picture on screen, in pixels.
    public static final float W = 32f, H = 66f;
    static final float SPEED = 250f; // pixels per second
    static final float SPRINT_MULTIPLIER = 1.5f; // how much faster we go while Shift is held

    // The hitbox is a small box around the feet, measured from the bottom-left of the picture.
    // Only the feet collide, so the head can overlap the wall above (it is a top-down game).
    static final float HITBOX_OFFSET_X = 6f, HITBOX_WIDTH = 20f;
    static final float HITBOX_OFFSET_Y = 6f, HITBOX_HEIGHT = 14f;

    public static final int MAX_LIVES = 6;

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

    /** Cuts a 4x4 walk sprite sheet (down, left, right, up) into 4 looping animations. */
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

    void restore(float x, float y, int lives) {
        this.x = x;
        this.y = y;
        this.lives = lives;
    }

    /** Draws the shadow and the current animation frame. Blinks after getting hit. */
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

    public float feetX() { return x + HITBOX_OFFSET_X; }
    public float feetY() { return y + HITBOX_OFFSET_Y; }

    /**
     * The tile row the feet are in. GameScreen uses it to draw the player
     * in front of or behind walls.
     */
    public int feetRow() {
        return (int) (feetY() / maze.tileHeight());
    }

    /** Returns true if the player's feet hitbox overlaps another game object. */
    public boolean hitsFeet(GameObject other) {
        return other.overlaps(feetX(), feetY(), HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /** Returns true if the player's feet hitbox overlaps the given rectangle. */
    public boolean hitsFeet(Rectangle rect) {
        return feetX() < rect.x + rect.width && feetX() + HITBOX_WIDTH > rect.x
            && feetY() < rect.y + rect.height && feetY() + HITBOX_HEIGHT > rect.y;
    }

    /** Returns true if the player's feet hitbox would not touch a wall at (px, py). */
    private boolean free(float px, float py) {
        return maze.isAreaFree(px + HITBOX_OFFSET_X, py + HITBOX_OFFSET_Y, HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /** Loses a life from an enemy or hazard, then cannot be hit again for 2 seconds. */
    public boolean takeDamage() {
        if (hitCooldown > 0) return false;
        lives--;
        hitCooldown = 2f;
        return true;
    }

    /** Changes the footstep volume, even if the sound is already playing. */
    void setSfxVolume(float volume) {
        sfxVolume = volume;
        if (stepId != -1) stepSound.setVolume(stepId, 0.14f * sfxVolume);
    }

    /** Stops the footstep sound, for example when the game is paused. */
    void stopFootsteps() {
        moving = false;
        updateStepSound();
    }

    /** Gives back one life, but never more than MAX_LIVES. */
    public void heal() {
        lives = Math.min(lives + 1, MAX_LIVES);
    }

    public void applySpeedBoost() {
        boostTimeLeft = BOOST_DURATION;
    }

    public boolean isSpeedBoosted() {
        return boostTimeLeft > 0f;
    }

    public boolean isDead() {
        return lives <= 0;
    }

    public int getLives() {
        return lives;
    }

    /** Frees the sprite sheet and footstep sound. */
    public void dispose() {
        walkSheet.dispose();
        stepSound.dispose();
    }
}
