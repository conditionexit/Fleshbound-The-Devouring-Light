package entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import java.util.*;

/**
 * A Chirurgeon enemy driven by a four-state AI machine ({@link AiState}):
 * {@code PATROL}, {@code ATTACK}, {@code EVADE}, and {@code RETREAT}.
 */
public class Enemy extends GameObject{
    /** AI states for enemy behaviour. */
    public enum AiState { PATROL, ATTACK, EVADE, RETREAT }

    /** Width of the enemy sprite on screen, in pixels. */
    public static final float W = 32f;
    /** Height of the enemy sprite on screen, in pixels. */
    public static final float H = 58f;
    static final float SPEED = 60f;                 // chase and return-home speed, in pixels per second
    static final float CHASE_RANGE = 200f;          // distance at which the enemy starts chasing the player
    static final float STOP_DIST = 4f;              // stops moving when already this close to the player

    static final float PATROL_SPEED = 35f;          // slower walking speed while pacing back and forth
    static final float PATROL_RANGE = 80f;          // max distance (left or right) from homeX while patrolling

    // Current horizontal patrol direction: +1 moves right, -1 moves left.
    private int patrolDir = 1;
    private AiState state = AiState.PATROL;

    // Collision hitbox: slightly narrower and shorter than the drawn sprite so
    // the enemy can fit comfortably through corridors without snagging on edges.
    private static final float HITBOX_OFFSET_X = 6f;
    private static final float HITBOX_OFFSET_Y = 6f;
    private static final float HITBOX_WIDTH = 20f;
    private static final float HITBOX_HEIGHT = 46f;

    private final float homeX, homeY;               // spawn position used as the center of the patrol zone
    private final Maze maze;

    // Four walking animations, indexed the same way as Player: 0 down, 1 left, 2 right, 3 up.
    @SuppressWarnings("unchecked")
    private final Animation<TextureRegion>[] walk = new Animation[4];
    private int dir = 0;
    private float stateTime;

    /**
     * Creates a new Chirurgeon enemy at the given world position.
     * The starting position is also saved as {@code (homeX, homeY)} for patrolling.
     *
     * @param x    starting x-coordinate (bottom-left of sprite)
     * @param y    starting y-coordinate (bottom-left of sprite)
     * @param maze the current level maze, used for wall collision and animations
     */
    public Enemy(float x, float y, Maze maze) {
        super(x, y, W, H);
        this.homeX = x;
        this.homeY = y;
        this.maze = maze;

        // Animated tile IDs 3, 7, 11, and 15 in chirurgeons.tsx correspond to the four directions.
        walk[0] = maze.animation("chirurgeons", 3);    // down
        walk[1] = maze.animation("chirurgeons", 7);    // left
        walk[2] = maze.animation("chirurgeons", 11);   // right
        walk[3] = maze.animation("chirurgeons", 15);   // up
    }

    /**
     * Computes the straight-line (Euclidean) distance from this enemy to {@code (px, py)}.
     *
     * @param px target x-coordinate
     * @param py target y-coordinate
     * @return distance in pixels
     */
    public float distanceTo(float px, float py) {
        float dx = px - x, dy = py - y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Checks whether the enemy's collision hitbox would be free of walls at {@code (px, py)}.
     *
     * @param px candidate sprite x-coordinate
     * @param py candidate sprite y-coordinate
     * @return {@code true} if no wall overlaps the hitbox at that position
     */
    private boolean free(float px, float py) {
        return maze.isAreaFree(px + HITBOX_OFFSET_X, py + HITBOX_OFFSET_Y, HITBOX_WIDTH, HITBOX_HEIGHT);
    }

    /** Returns the enemy's current {@link AiState}. */
    public AiState getState() {
        return state;
    }

    /**
     * Pure state-transition rule for the enemy AI:
     * inside {@link #CHASE_RANGE}, {@code EVADE} if the player is speed-boosted, otherwise {@code ATTACK};
     * outside {@link #CHASE_RANGE}, {@code RETREAT} if off the patrol line, otherwise {@code PATROL}.
     */
    static AiState nextState(float playerDistance, boolean playerBoosted, boolean offPatrolLine) {
        if (playerDistance < CHASE_RANGE) {
            return playerBoosted ? AiState.EVADE : AiState.ATTACK;
        }
        return offPatrolLine ? AiState.RETREAT : AiState.PATROL;
    }

    /**
     * Updates the enemy for one frame using its four-state AI machine.
     *
     * @param dt            elapsed time since the last frame, in seconds
     * @param playerX       current player x-coordinate
     * @param playerY       current player y-coordinate
     * @param playerBoosted true while the player has an active speed boost
     */
    public void update(float dt, float playerX, float playerY, boolean playerBoosted) {
        float oldX = x;
        float oldY = y;

        float playerDistance = distanceTo(playerX, playerY);
        // The 2px and +5px buffers avoid floating-point overshoot triggering RETREAT during normal patrol.
        boolean offPatrolLine = Math.abs(y - homeY) > 2f || Math.abs(x - homeX) > PATROL_RANGE + 5f;
        state = nextState(playerDistance, playerBoosted, offPatrolLine);

        switch (state) {
            case PATROL:
                patrol(dt);
                break;
            case ATTACK:
                if (playerDistance > STOP_DIST) moveToward(playerX, playerY, playerDistance, dt);
                break;
            case EVADE:
                moveAway(playerX, playerY, playerDistance, dt);
                break;
            case RETREAT:
                moveToward(homeX, homeY, distanceTo(homeX, homeY), dt);
                break;
        }

        // Pick the facing direction and advance the walk animation using how far we
        // actually moved (after wall collision), not how far we tried to move.
        updateAnimation(dt, x - oldX, y - oldY);
    }

    /**
     * Chooses which direction the enemy faces based on its actual movement this frame
     * and advances the walking animation timer.
     *
     * @param dt elapsed time since the last frame, in seconds
     * @param dx actual horizontal movement this frame, in pixels
     * @param dy actual vertical movement this frame, in pixels
     */
    private void updateAnimation(float dt, float dx, float dy) {
        if (dx == 0 && dy == 0) {
            stateTime = 0; // standing still: reset to the idle first frame
            return;
        }

        // Only switch between sideways and up/down when one axis is clearly larger
        // (by at least 20%). Without this deadzone, diagonal movement would make the
        // sprite rapidly flicker between two directions.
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

    private void navigate(float tx, float ty, float dt) {
        if (clearLine(tx, ty)) goal = new Vector2(tx, ty);
        else if (goal == null || distanceTo(goal.x, goal.y) < 1f) goal = bfs(tx, ty);
        float distance = distanceTo(goal.x, goal.y);
        if (distance > 0) moveToward(goal.x, goal.y, distance, dt);
    }

    private boolean clearLine(float tx, float ty) {
        for (float t = 0; t <= 1; t += 0.02f)
            if (!free(x + (tx - x) * t, y + (ty - y) * t)) return false;
        return true;
    }

    // BFS: returns the first step of the shortest path to the target.
    private Vector2 bfs(float tx, float ty) {
        Map<Vector2, Vector2> firstStep = new HashMap<>();
        Queue<Vector2> queue = new ArrayDeque<>();
        Vector2 start = new Vector2(x, y), best = start;
        firstStep.put(start, start);
        queue.add(start);
        while (!queue.isEmpty() && firstStep.size() < 6000) {
            Vector2 cell = queue.poll();
            if (cell.dst(tx, ty) < best.dst(tx, ty)) best = cell;
            if (cell.dst(tx, ty) < 8) break;
            for (int[] d : DIRS) {
                Vector2 next = new Vector2(cell.x + d[0] * 8, cell.y + d[1] * 8);
                if (firstStep.containsKey(next) || !free(next.x, next.y)) continue;
                firstStep.put(next, cell == start ? next : firstStep.get(cell));
                queue.add(next);
            }
        }
        return firstStep.get(best);
    }

    /**
     * Moves the enemy toward {@code (targetX, targetY)} at {@link #SPEED} while
     * sliding along walls, clamping the step so it never overshoots the target.
     *
     * @param targetX  destination x-coordinate
     * @param targetY  destination y-coordinate
     * @param distance precomputed straight-line distance to the target (must be {@code > 0})
     * @param dt       elapsed time since the last frame, in seconds
     */
    private void moveToward(float targetX, float targetY, float distance, float dt) {
        // Clamp step distance to the remaining gap so a lag spike cannot jump past the target.
        float travel = Math.min(SPEED * dt, distance);

        // Divide by distance to turn (target - position) into a unit vector (length 1),
        // then multiply by travel to get the exact x/y step for this frame.
        float dx = (targetX - x) / distance * travel;
        float dy = (targetY - y) / distance * travel;

        Vector2 next = Movement.moveWithSlide(x, y, dx, dy, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;
    }

    /** Moves the enemy directly away from {@code (targetX, targetY)} at {@link #SPEED}. */
    private void moveAway(float targetX, float targetY, float distance, float dt) {
        float travel = SPEED * dt;
        float dx = distance > 0f ? (x - targetX) / distance * travel : travel;
        float dy = distance > 0f ? (y - targetY) / distance * travel : 0f;
        Vector2 next = Movement.moveWithSlide(x, y, dx, dy, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;
    }

    /**
     * Paces right, left, up and down around {@code (homeX, homeY)} at {@link #PATROL_SPEED},
     * turning back when the enemy bumps into a wall or reaches the edge of its {@link #PATROL_RANGE}.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    private void patrol(float dt) {
        int sign = goingBack ? -1 : 1;
        float step = PATROL_SPEED * dt, beforeX = x, beforeY = y;
        Vector2 next = Movement.moveWithSlide(x, y, DIRS[patrolDir][0] * sign * step, DIRS[patrolDir][1] * sign * step, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;

        boolean hitWall = Math.abs(x - beforeX) + Math.abs(y - beforeY) < 0.1f;
        float out = (x - homeX) * DIRS[patrolDir][0] + (y - homeY) * DIRS[patrolDir][1];
        if (!goingBack && (hitWall || out >= PATROL_RANGE)) goingBack = true;
        else if (goingBack && (hitWall || out <= 0)) {
            goingBack = false;
            patrolDir = (patrolDir + 1) % 4;
        }
    }

    /**
     * Returns the tile row the enemy is currently standing in, used by
     * {@link GameScreen} to draw characters and walls in the correct front-to-back order.
     *
     * @param tileHeight height of one map tile, in pixels
     * @return zero-based tile row index
     */
    public int row(float tileHeight) {
        return (int) (y / tileHeight);
    }

    /**
     * Draws the current walking animation frame of the enemy.
     *
     * @param batch the active {@link SpriteBatch} to draw into
     */
    public void draw(SpriteBatch batch) {
        batch.draw(walk[dir].getKeyFrame(stateTime), x, y, W, H);
    }
}
