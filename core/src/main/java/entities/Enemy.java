package entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;

/**
 * A Chirurgeon enemy. It chases the player when the player is close,
 * otherwise it walks back to where it started.
 */
public class Enemy {
    public static final float W = 32f, H = 58f;     // size of the picture on screen
    static final float SPEED = 60f;                 // pixels per second
    static final float CHASE_RANGE = 200f;          // starts chasing when the player is this close
    static final float STOP_DIST = 4f;              // stops when this close to the player

    // Hitbox: a box a bit narrower than the picture.
    private static final float HITBOX_OFFSET_X = 6f;
    private static final float HITBOX_OFFSET_Y = 6f;
    private static final float HITBOX_WIDTH = 20f;
    private static final float HITBOX_HEIGHT = 46f;

    public float x, y;                              // bottom-left corner of the picture
    private final float homeX, homeY;               // where the enemy started
    private final Maze maze;

    // Same idea as in Player: 0 down, 1 left, 2 right, 3 up.
    @SuppressWarnings("unchecked")
    private final Animation<TextureRegion>[] walk = new Animation[4];
    private int dir = 0;
    private float stateTime;

    public Enemy(float x, float y, Maze maze) {
        this.x = x;
        this.y = y;
        this.homeX = x;
        this.homeY = y;
        this.maze = maze;

        // The animated tiles 3, 7, 11 and 15 in chirurgeons.tsx are the four walking animations.
        walk[0] = maze.animation("chirurgeons", 3);    // down
        walk[1] = maze.animation("chirurgeons", 7);    // left
        walk[2] = maze.animation("chirurgeons", 11);   // right
        walk[3] = maze.animation("chirurgeons", 15);   // up
    }

    /** Straight-line distance from the enemy to the point (px, py). */
    public float distanceTo(float px, float py) {
        float dx = px - x, dy = py - y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** Returns true if the enemy's hitbox would not touch a wall at (px, py). */
    private boolean free(float px, float py) {
        return maze.isAreaFree(px + HITBOX_OFFSET_X, py + HITBOX_OFFSET_Y, HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /**
     * Called every frame. Chases the player if close enough, otherwise walks home.
     *
     * @param dt      seconds since the last frame
     * @param playerX player x
     * @param playerY player y
     */
    public void update(float dt, float playerX, float playerY) {
        float oldX = x;
        float oldY = y;

        float playerDistance = distanceTo(playerX, playerY);
        if (playerDistance >= CHASE_RANGE) {
            float homeDistance = distanceTo(homeX, homeY);
            if (homeDistance > 2f) {
                moveToward(homeX, homeY, homeDistance, dt);
            }
        } else if (playerDistance > STOP_DIST) {
            moveToward(playerX, playerY, playerDistance, dt);
        }

        // Use how far we really moved (walls can stop us) to pick the animation.
        updateAnimation(dt, x - oldX, y - oldY);
    }

    /** Picks which way the enemy faces from its movement and moves the animation forward. */
    private void updateAnimation(float dt, float dx, float dy) {
        if (dx == 0 && dy == 0) {
            stateTime = 0; // standing still: show the first frame
            return;
        }

        // Only switch between "sideways" and "up/down" when one is clearly bigger
        // (20% more). Otherwise, when walking diagonally, the picture would flicker.
        boolean horizontal = dir == 1 || dir == 2;
        if (Math.abs(dx) > Math.abs(dy) * 1.2f) {
            horizontal = true;
        } else if (Math.abs(dy) > Math.abs(dx) * 1.2f) {
            horizontal = false;
        }

        if (horizontal) {
            if (dx < 0) dir = 1; // left
            else dir = 2;        // right
        } else {
            if (dy < 0) dir = 0; // down
            else dir = 3;        // up
        }

        stateTime += dt;
    }

    /** Moves toward the target, but never further than the target itself. */
    private void moveToward(float targetX, float targetY, float distance, float dt) {
        float travel = Math.min(SPEED * dt, distance);
        // (target - position) / distance is a direction of length 1.
        float dx = (targetX - x) / distance * travel;
        float dy = (targetY - y) / distance * travel;
        Vector2 next = Movement.moveWithSlide(x, y, dx, dy, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;
    }

    /** The tile row the enemy is in, used for drawing in the right order. */
    public int row(float tileHeight) {
        return (int) (y / tileHeight);
    }

    /** Draws the current animation frame. */
    public void draw(SpriteBatch batch) {
        batch.draw(walk[dir].getKeyFrame(stateTime), x, y, W, H);
    }
}
