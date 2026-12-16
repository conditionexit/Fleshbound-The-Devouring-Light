package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import entities.menu.LevelRegistry;

/**
 * The screen where the game is played. It creates the level, updates
 * everything each frame and draws the maze, characters and HUD.
 *
 * @author Fuad Jafarli (with Mahammad, Islam and Yusif)
 */
public class GameScreen extends ScreenAdapter {
    // The camera shows a 640 x 500 part of the world; FitViewport scales it to the window.
    OrthographicCamera camera = new OrthographicCamera();
    Viewport viewport = new FitViewport(640, 500, camera);
    SpriteBatch batch;

    Maze maze;
    Player player;
    Array<Enemy> enemies = new Array<>();
    Hud hud;
    private TrapRenderer trapRenderer;
    private Texture sawTexture;

    Key key;
    Texture keyTexture;
    Potion potion;
    Texture potionTexture;
    SpeedBoost speedBoost;
    Texture speedBoostTexture;
    private Texture arrowTexture;
    private TextureRegion arrowRegion;

    private final Rectangle playerBounds = new Rectangle();

    private Sound chirgeonAttackSound;
    private Sound healthPotionSound;
    private Sound keyCollectSound;
    private Sound trapDamageSound;

    private boolean paused;
    // Tracks whether show() has already loaded the level so resuming from PauseScreen won't reload it.
    private boolean initialized;

    private final Main game;
    private final String levelFile;

    private final int level;
    private boolean finished;

    public GameScreen(Main game, String levelFile, int level) {
        this.game = game;
        this.levelFile = levelFile;
        this.level = level;
    }

    /**
     * Called when this screen becomes active. Loads the level and creates all
     * entities on the first call; subsequent calls (when resuming from pause)
     * skip re-initialization so gameplay state is preserved.
     */
    @Override
    public void show() {
        // libGDX calls show() every time setScreen() switches back to this screen.
        // Returning early prevents reloading the map and duplicating enemies on resume.
        if (initialized) {
            return;
        }
        initialized = true;

        batch = new SpriteBatch();

        maze = new Maze(levelFile);
        if (!maze.isLoaded()) {
            return; // render() will just show a black screen
        }

        player = new Player(maze);
        player.setSfxVolume(game.audio().sfxVolume());
        chirgeonAttackSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/ChirgeonAttacking.wav"));
        healthPotionSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/HealthPotion.wav"));
        keyCollectSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/KeyCollect.wav"));
        trapDamageSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/TrapDamage.wav"));
        trapRenderer = new TrapRenderer();
        sawTexture = new Texture("saw.png");

        if (maze.exitArea != null) {
            arrowTexture = new Texture("arrow.png");
            arrowTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            arrowRegion = new TextureRegion(arrowTexture);
        }

        if (maze.keySpawn != null) {
            key = new Key(maze.keySpawn.x, maze.keySpawn.y);
        }
        keyTexture = new Texture("key.png"); // always loaded, the HUD also uses it
        keyTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);

        if (maze.potionSpawn != null) {
            potion = new Potion(maze.potionSpawn.x, maze.potionSpawn.y);
            potionTexture = new Texture("potions/health potion 64 x 64.png");
            potionTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        if (maze.speedBoostSpawn != null) {
            speedBoost = new SpeedBoost(maze.speedBoostSpawn.x, maze.speedBoostSpawn.y);
            speedBoostTexture = new Texture("potions/speed boost 64 x 64.png");
            speedBoostTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }

        // Enemy spawn points are the center of the enemy, but we store the bottom-left corner.
        for (Vector2 s : maze.enemySpawns) {
            enemies.add(new Enemy(s.x - Enemy.W / 2, s.y - Enemy.H / 2, maze));
        }

        hud = new Hud(640, 500, keyTexture);

        if (game.save().hasProgress(level)) {
            player.restore(game.save().savedX(), game.save().savedY(), game.save().savedLives());
            if (key != null && game.save().savedKey()) key.collect();
            if (potion != null && game.save().savedPotion()) potion.consume();
        }
    }

    private void saveProgress() {
        game.persistRun();
        if (finished || player == null) return;
        game.save().saveProgress(level, player.x, player.y, player.getLives(),
            key != null && key.isCollected(),
            potion != null && potion.isConsumed());
    }

    @Override
    public void resize(int w, int h) {
        viewport.update(w, h);
    }

    /** Called every frame: updates the game, then draws it. */
    @Override
    public void render(float delta) {
        // Clear the screen to black.
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Pause the level in memory and open PauseScreen instead of destroying GameScreen.
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.pauseGame();
            return;
        }

        if (!maze.isLoaded()) {
            return; // the map failed to load, so there is nothing to draw
        }

        if (!paused) {
            updateGame(delta);
        }

        viewport.apply();
        updateCamera();
        maze.renderGround(camera);
        renderWorld();
        drawGateArrow();
        String levelText = (level+1) + "/" + LevelRegistry.count();
        hud.draw(batch, player.getLives(), Player.MAX_LIVES,
            key != null && key.isCollected(), levelText,
            RunTimer.format(game.runTimer().elapsed()));
    }

    /**
     * Draws the world from the top row to the bottom row.
     * In each row we draw items, enemies and the player first, then the walls
     * of that row. This way a wall below a character covers it, and a wall
     * above a character is covered by it.
     */
    private void renderWorld() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        trapRenderer.draw(batch, maze.traps);
        for (Saw s : maze.saws) batch.draw(sawTexture, s.getX(), s.getY(), s.getWidth(), s.getHeight());

        int feetRow = player.feetRow();
        for (int row = maze.rows() - 1; row >= 0; row--) {
            if (key != null && !key.isCollected() && (int) (key.getY() / maze.tileHeight()) == row) {
                batch.draw(keyTexture, key.getX() - 12, key.getY() - 12, 24, 24);
            }
            if (potion != null && !potion.isConsumed() && (int) (potion.getY() / maze.tileHeight()) == row) {
                batch.draw(potionTexture, potion.getX() - 12, potion.getY() - 12, 24, 24);
            }
            if (speedBoost != null && !speedBoost.isConsumed() && (int) (speedBoost.getY() / maze.tileHeight()) == row) {
                batch.draw(speedBoostTexture, speedBoost.getX() - 12, speedBoost.getY() - 12, 24, 24);
            }
            for (Enemy e : enemies) {
                if (e.row(maze.tileHeight()) == row) e.draw(batch);
            }
            if (row == feetRow) player.draw(batch);
            maze.drawRow(batch, row);
        }

        batch.end();
    }

    /** Draws a small arrow above the player that points to the exit. */
    private void drawGateArrow() {
        if (arrowTexture == null) return;

        float targetX = maze.exitArea.x + maze.exitArea.width / 2f;
        float targetY = maze.exitArea.y + maze.exitArea.height / 2f;
        float playerX = player.x + Player.W / 2f;
        float playerY = player.y + Player.H / 2f;
        // atan2 gives the angle from the player to the exit.
        float angle = (float) Math.toDegrees(Math.atan2(targetY - playerY, targetX - playerX));
        float rotation = angle - 90f; // arrow.png points up, which is already 90 degrees
        float size = 18f;

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.setColor(1f, 1f, 1f, 0.7f);
        // x, y, rotation center (bottom middle), width, height, scale x, scale y, rotation
        batch.draw(arrowRegion,
            playerX - size / 2f, player.y + Player.H + 2f,
            size / 2f, 0f, size, size, 1f, 1f, rotation);
        batch.setColor(1f, 1f, 1f, 1f);
        batch.end();
    }

    /** One step of the game logic. */
    private void updateGame(float dt) {
        game.runTimer().update(dt);
        player.update(dt);
        updateEnemies(dt);
        updateTraps(dt);
        for (Saw s : maze.saws) {
            if (s.overlaps(player.x + Player.HITBOX_OFFSET_X, player.y + Player.HITBOX_OFFSET_Y,
                Player.HITBOX_WIDTH, Player.HITBOX_HEIGHT)) player.takeDamage();
        }
        collectItems();

        if (player.isDead()) {
            finished = true;
            game.save().clearProgress();
            game.showGameOver();
            return;
        }

        checkExit();
    }

    private void updateEnemies(float dt) {
        for (Enemy enemy : enemies) {
            enemy.update(dt, player.x, player.y, player.isSpeedBoosted());
            if (enemy.distanceTo(player.x, player.y) < 24f) {
                int livesBefore = player.getLives();
                player.takeDamage();
                if (player.getLives() < livesBefore) {
                    chirgeonAttackSound.play(game.audio().sfxVolume() * 0.8f);
                }
            }
        }
    }

    private void updateTraps(float dt) {
        float feetX = player.x + Player.HITBOX_OFFSET_X;
        float feetY = player.y + Player.HITBOX_OFFSET_Y;
        for (Trap trap : maze.traps) {
            boolean hit = trap.update(dt, feetX, feetY,
                Player.HITBOX_WIDTH, Player.HITBOX_HEIGHT, !player.isDead());
            if (hit) {
                int livesBefore = player.getLives();
                player.takeDamage(); // traps use the same damage property as enemies
                if (player.getLives() < livesBefore) {
                    trapDamageSound.play(game.audio().sfxVolume() * 0.8f);
                }
            }
        }
    }

    /** After dying: player back to spawn with full lives, key and potion back, traps reset. */
    private void restartLevel() {
        player.reset();
        if (key != null) key.drop();
        if (potion != null) potion.drop();
        if (speedBoost != null) speedBoost.drop();
        for (Trap trap : maze.traps) trap.reset();
    }

    /** libGDX calls this when the window is minimized. */
    @Override
    public void pause() {
        paused = true;
        saveProgress();
        if (player != null) player.stopFootsteps();
    }

    @Override
    public void resume() {
        paused = false;
    }

    public int level() { return level; }

    /** Called when we leave this screen. */
    @Override
    public void hide() {
        saveProgress();
        if (player != null) player.stopFootsteps();
    }

    /** Follows the player, but stops at the edges of the map. */
    private void updateCamera() {
        float halfW = camera.viewportWidth / 2;
        float halfH = camera.viewportHeight / 2;
        float camX = MathUtils.clamp(player.x + Player.W / 2, halfW, maze.pixelWidth() - halfW);
        float camY = MathUtils.clamp(player.y + Player.H / 2, halfH, maze.pixelHeight() - halfH);
        camera.position.set(camX, camY, 0);
        camera.update();
    }

    private void collectItems() {
        if (key != null && !key.isCollected() && isNearPlayer(key.getX(), key.getY())) {
            key.collect();
            keyCollectSound.play(game.audio().sfxVolume() * 0.95f);
        }
        // The potion is only used if the player is missing at least one life.
        if (potion != null && !potion.isConsumed() && isNearPlayer(potion.getX(), potion.getY())
            && player.getLives() < Player.MAX_LIVES) {
            potion.consume();
            player.heal();
            healthPotionSound.play(game.audio().sfxVolume() * 0.9f);
        }
        if (speedBoost != null && !speedBoost.isConsumed() && isNearPlayer(speedBoost.getX(), speedBoost.getY())) {
            speedBoost.consume();
            player.applySpeedBoost();
        }
    }

    /** True if the point is less than 24 pixels from the middle of the player. */
    private boolean isNearPlayer(float x, float y) {
        float dx = player.x + Player.W / 2 - x;
        float dy = player.y + Player.H / 2 - y;
        return dx * dx + dy * dy < 24f * 24f; // comparing squares avoids Math.sqrt
    }

    /** If the player has the key and stands on the exit, go to the next level. */
    private void checkExit() {
        if (key == null || !key.isCollected()) return;
        if (maze.exitArea == null) return;

        playerBounds.set(
            player.x + Player.HITBOX_OFFSET_X,
            player.y + Player.HITBOX_OFFSET_Y,
            Player.HITBOX_WIDTH,
            Player.HITBOX_HEIGHT
        );

        if (maze.exitArea.overlaps(playerBounds)) {
            finished = true;
            game.save().completeLevel(game.currentLevel());
            game.nextLevel();
        }
    }

    /**
     * Frees everything this screen loaded. Some fields can be null if the
     * map failed to load or the screen was never shown, so we check first.
     */
    @Override
    public void dispose() {
        if (maze != null) maze.dispose();
        if (player != null) player.dispose();
        if (batch != null) batch.dispose();
        if (keyTexture != null) keyTexture.dispose();
        if (arrowTexture != null) arrowTexture.dispose();
        if (hud != null) hud.dispose();
        if (trapRenderer != null) trapRenderer.dispose();
        if (sawTexture != null) sawTexture.dispose();
        if (potionTexture != null) potionTexture.dispose();
        if (speedBoostTexture != null) speedBoostTexture.dispose();
        if (chirgeonAttackSound != null) chirgeonAttackSound.dispose();
        if (healthPotionSound != null) healthPotionSound.dispose();
        if (keyCollectSound != null) keyCollectSound.dispose();
        if (trapDamageSound != null) trapDamageSound.dispose();
    }
}
