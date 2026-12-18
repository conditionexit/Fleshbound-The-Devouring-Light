package entities;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

/**
 * A Chirurgeon enemy driven by a four-state AI machine ({@link AiState}):
 * {@code PATROL}, {@code ATTACK}, {@code EVADE}, and {@code RETREAT}.
 */
public class Enemy extends GameObject {
    /** AI states for enemy behaviour. */
    public enum AiState {
        /** Pacing around the home spawn point while the player is out of range. */
        PATROL,
        /** Actively chasing the player inside chase range. */
        ATTACK,
        /** Fleeing away from a speed-boosted player inside chase range. */
        EVADE,
        /** Navigating back to the home spawn point after losing the player. */
        RETREAT
    }

    /** Width of the enemy sprite on screen, in pixels. */
    public static final float W = 32f;
    /** Height of the enemy sprite on screen, in pixels. */
    public static final float H = 58f;
    static final float SPEED = 60f;                 // chase and return-home speed, in pixels per second
    static final float CHASE_RANGE = 200f;          // distance at which the enemy starts chasing the player
    static final float STOP_DIST = 4f;              // stops moving when already this close to the player

    static final float PATROL_SPEED = 35f;          // slower walking speed while pacing back and forth
    static final float PATROL_RANGE = 80f;          // max distance (left or right) from homeX while patrolling

    // Patrol directions in order: right, left, up, down.
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private int patrolDir = 0;
    private boolean goingBack;
    private boolean atHome = true;
    private Vector2 goal; // next BFS step, null if we don't have one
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
    private final List<Animation<TextureRegion>> walk;
    private int dir = 0;
    private float stateTime;

    /**
     * Creates a new Chirurgeon enemy at the given world position.
     * The starting position is also saved as {@code (homeX, homeY)} for patrolling.
     *
     * @param x         starting x-coordinate (bottom-left of sprite)
     * @param y         starting y-coordinate (bottom-left of sprite)
     * @param maze      the current level maze, used for wall collision
     * @param walkSheet shared chirurgeon walk sprite sheet texture
     */
    public Enemy(float x, float y, Maze maze, Texture walkSheet) {
        super(x, y, W, H);
        this.homeX = x;
        this.homeY = y;
        this.maze = maze;

        // Rows in chirurgeons_walk.png are down, left, right, up (4 frames of 104x217 with 5px margin).
        this.walk = Player.loadWalkAnimations(walkSheet, 104, 217, 5);
    }

    /**
     * Computes the straight-line (Euclidean) distance from this enemy to {@code (px, py)}.
     *
     * @param px target x-coordinate
     * @param py target y-coordinate
     * @return distance in pixels
     */
    public float distanceTo(float px, float py) {
        float dx = px - x;
        float dy = py - y;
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

    /**
     * Returns the enemy's current {@link AiState}.
     *
     * @return active AI state
     */
    public AiState getState() {
        return state;
    }

    /**
     * Pure state-transition rule for the enemy AI:
     * inside {@link #CHASE_RANGE}, returns {@code EVADE} if the player is speed-boosted
     * or {@code ATTACK} otherwise; outside {@link #CHASE_RANGE}, returns {@code RETREAT}
     * if off the patrol line or {@code PATROL} otherwise.
     *
     * @param playerDistance straight-line distance to the player, in pixels
     * @param playerBoosted  {@code true} while the player has an active speed boost
     * @param offPatrolLine  {@code true} if the enemy has left its home patrol position
     * @return next {@link AiState}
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

        AiState prevState = state;
        float playerDistance = distanceTo(playerX, playerY);
        state = nextState(playerDistance, playerBoosted, !atHome);
        if (state != prevState) goal = null;

        switch (state) {
            case PATROL:
                patrol(dt);
                break;
            case ATTACK:
                atHome = false;
                goingBack = false;
                if (playerDistance > STOP_DIST) navigate(playerX, playerY, dt);
                break;
            case EVADE:
                atHome = false;
                goingBack = false;
                moveAway(playerX, playerY, dt);
                break;
            case RETREAT:
                navigate(homeX, homeY, dt);
                if (distanceTo(homeX, homeY) < 2f) {
                    atHome = true;
                    goal = null;
                }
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

    /**
     * Moves toward {@code (tx, ty)} directly when line of sight is unobstructed,
     * otherwise follows the next BFS tile waypoint.
     *
     * @param tx target x-coordinate in world pixels
     * @param ty target y-coordinate in world pixels
     * @param dt elapsed time since the last frame, in seconds
     */
    private void navigate(float tx, float ty, float dt) {
        if (clearLine(tx, ty)) {
            goal = new Vector2(tx, ty);
        } else if (goal == null || distanceTo(goal.x, goal.y) < 4f) {
            goal = bfsNextStep(tx, ty);
        }
        float distance = distanceTo(goal.x, goal.y);
        if (distance > 0) moveToward(goal.x, goal.y, distance, dt);
    }

    /**
     * Samples points every 16 pixels along the straight segment to {@code (tx, ty)}
     * to check whether the enemy can walk straight there without hitting a wall.
     *
     * @param tx target x-coordinate in world pixels
     * @param ty target y-coordinate in world pixels
     * @return {@code true} if every sampled point is wall-free
     */
    private boolean clearLine(float tx, float ty) {
        float dist = distanceTo(tx, ty);
        int steps = Math.max(1, (int) (dist / 16f));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            if (!free(x + (tx - x) * t, y + (ty - y) * t)) return false;
        }
        return true;
    }

    /**
     * Runs breadth-first search on the tile grid and returns the world position
     * of the first step along the shortest path toward {@code (tx, ty)} (or the
     * closest reachable tile if blocked).
     *
     * @param tx target x-coordinate in world pixels
     * @param ty target y-coordinate in world pixels
     * @return next waypoint coordinate in world pixels
     */
    private Vector2 bfsNextStep(float tx, float ty) {
        int cols = maze.cols();
        int rows = maze.rows();
        float tileW = maze.tileWidth();
        float tileH = maze.tileHeight();

        int startCol = MathUtils.clamp((int) ((x + HITBOX_OFFSET_X) / tileW), 0, cols - 1);
        int startRow = MathUtils.clamp((int) ((y + HITBOX_OFFSET_Y) / tileH), 0, rows - 1);
        int goalCol = MathUtils.clamp((int) ((tx + HITBOX_OFFSET_X) / tileW), 0, cols - 1);
        int goalRow = MathUtils.clamp((int) ((ty + HITBOX_OFFSET_Y) / tileH), 0, rows - 1);

        if (startCol == goalCol && startRow == goalRow) {
            return new Vector2(tx, ty);
        }

        boolean[][] visited = new boolean[rows][cols];
        int[][] firstCol = new int[rows][cols];
        int[][] firstRow = new int[rows][cols];
        Queue<int[]> queue = new ArrayDeque<>();

        visited[startRow][startCol] = true;
        firstCol[startRow][startCol] = startCol;
        firstRow[startRow][startCol] = startRow;
        queue.add(new int[]{startCol, startRow});

        int bestCol = startCol;
        int bestRow = startRow;
        int bestDist = Math.abs(goalCol - startCol) + Math.abs(goalRow - startRow);

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int c = cell[0];
            int r = cell[1];

            int dist = Math.abs(goalCol - c) + Math.abs(goalRow - r);
            if (dist < bestDist) {
                bestDist = dist;
                bestCol = c;
                bestRow = r;
            }
            if (c == goalCol && r == goalRow) break;

            for (int[] d : DIRS) {
                int nc = c + d[0];
                int nr = r + d[1];
                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows) continue;
                if (visited[nr][nc] || !free(nc * tileW, nr * tileH)) continue;

                visited[nr][nc] = true;
                if (c == startCol && r == startRow) {
                    firstCol[nr][nc] = nc;
                    firstRow[nr][nc] = nr;
                } else {
                    firstCol[nr][nc] = firstCol[r][c];
                    firstRow[nr][nc] = firstRow[r][c];
                }
                queue.add(new int[]{nc, nr});
            }
        }

        int stepCol = firstCol[bestRow][bestCol];
        int stepRow = firstRow[bestRow][bestCol];
        if (stepCol == startCol && stepRow == startRow) {
            return new Vector2(tx, ty);
        }
        return new Vector2(stepCol * tileW, stepRow * tileH);
    }

    /**
     * Moves the enemy along {@code (dirX, dirY)} by {@code travel} pixels using
     * wall-sliding collision.
     *
     * @param dirX   horizontal direction component
     * @param dirY   vertical direction component
     * @param travel distance to move in pixels
     */
    private void moveBy(float dirX, float dirY, float travel) {
        Vector2 step = Movement.scaleDirection(dirX, dirY, travel);
        Vector2 next = Movement.moveWithSlide(x, y, step.x, step.y, (px, py) -> free(px, py));
        x = next.x;
        y = next.y;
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
        moveBy(targetX - x, targetY - y, travel);
    }

    /**
     * Moves the enemy directly away from {@code (targetX, targetY)} at {@link #SPEED}.
     *
     * @param targetX x-coordinate to flee from
     * @param targetY y-coordinate to flee from
     * @param dt      elapsed time since the last frame, in seconds
     */
    private void moveAway(float targetX, float targetY, float dt) {
        float dirX = x - targetX;
        float dirY = y - targetY;
        if (dirX == 0f && dirY == 0f) dirX = 1f;
        moveBy(dirX, dirY, SPEED * dt);
    }

    /**
     * Paces right, left, up and down around {@code (homeX, homeY)} at {@link #PATROL_SPEED},
     * turning back when the enemy bumps into a wall or reaches the edge of its {@link #PATROL_RANGE}.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    private void patrol(float dt) {
        float beforeX = x;
        float beforeY = y;
        float step = PATROL_SPEED * dt;

        if (!goingBack) {
            moveBy(DIRS[patrolDir][0], DIRS[patrolDir][1], step);
            boolean hitWall = Math.abs(x - beforeX) + Math.abs(y - beforeY) < 0.1f;
            if (hitWall || distanceTo(homeX, homeY) >= PATROL_RANGE) {
                goingBack = true;
            }
        } else {
            float distHome = distanceTo(homeX, homeY);
            moveBy(homeX - x, homeY - y, Math.min(step, distHome));
            boolean hitWall = Math.abs(x - beforeX) + Math.abs(y - beforeY) < 0.1f;
            if (hitWall || distanceTo(homeX, homeY) < 2f) {
                goingBack = false;
                patrolDir = (patrolDir + 1) % 4;
            }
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
        batch.draw(walk.get(dir).getKeyFrame(stateTime), x, y, W, H);
    }
}
