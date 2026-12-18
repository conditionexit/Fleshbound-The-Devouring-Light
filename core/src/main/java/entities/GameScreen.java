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
    private Texture enemySheet;
    private Texture sawTexture;

    Item key;
    Texture keyTexture;
    Item potion;
    Texture potionTexture;
    Item speedBoost;
    Texture speedBoostTexture;
    private Texture arrowTexture;
    private TextureRegion arrowRegion;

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

    /**
     * Creates a gameplay screen for a specific level. Resources and entities are
     * loaded lazily in {@link #show()}.
     *
     * @param game      main game controller used for screen transitions, audio, and saves
     * @param levelFile map file name inside {@code assets/}
     * @param level     0-based level index in {@link LevelRegistry}
     */
    public GameScreen(Main game, String levelFile, int level) {
        this.game = game;
        this.levelFile = levelFile;
        this.level = level;
    }

    /**
     * Loads a texture from {@code assets/} with nearest-neighbor filtering to
     * keep pixel art crisp.
     *
     * @param path relative texture path inside {@code assets/}
     * @return loaded {@link Texture}
     */
    private static Texture loadPixelTexture(String path) {
        Texture tex = new Texture(path);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return tex;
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
            if (player != null) player.setSfxVolume(game.audio().sfxVolume());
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
        chirgeonAttackSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/ChirgeonAttacking.ogg"));
        healthPotionSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/HealthPotion.ogg"));
        keyCollectSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/KeyCollect.ogg"));
        trapDamageSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/TrapDamage.ogg"));
        trapRenderer = new TrapRenderer();
        enemySheet = loadPixelTexture("chirurgeons_walk.png");
        sawTexture = new Texture("saw.png");

        if (maze.exitArea != null) {
            arrowTexture = loadPixelTexture("arrow.png");
            arrowRegion = new TextureRegion(arrowTexture);
        }

        if (maze.keySpawn != null) {
            key = new Item(maze.keySpawn.x, maze.keySpawn.y);
        }
        keyTexture = loadPixelTexture("key.png"); // always loaded, the HUD also uses it

        if (maze.potionSpawn != null) {
            potion = new Item(maze.potionSpawn.x, maze.potionSpawn.y);
            potionTexture = loadPixelTexture("potions/health potion 64 x 64.png");
        }
        if (maze.speedBoostSpawn != null) {
            speedBoost = new Item(maze.speedBoostSpawn.x, maze.speedBoostSpawn.y);
            speedBoostTexture = loadPixelTexture("potions/speed boost 64 x 64.png");
        }

        // Enemy spawn points are the center of the enemy, but we store the bottom-left corner.
        for (Vector2 s : maze.enemySpawns) {
            enemies.add(new Enemy(s.x - Enemy.W / 2, s.y - Enemy.H / 2, maze, enemySheet));
        }

        hud = new Hud(640, 500, keyTexture);

        if (game.save().hasProgress(level)) {
            player.restore(game.save().savedX(), game.save().savedY(), game.save().savedLives());
            if (key != null && game.save().savedKey()) key.collect();
            if (potion != null && game.save().savedPotion()) potion.collect();
        }
    }

    /** Persists the run timer and current mid-level player state to disk if the level is still active. */
    private void saveProgress() {
        game.persistRun();
        if (finished || player == null) return;
        game.save().saveProgress(level, player.x, player.y, player.getLives(),
            key != null && key.isCollected(),
            potion != null && potion.isCollected());
    }

    /**
     * Updates the game viewport when the window size changes.
     *
     * @param w new window width in pixels
     * @param h new window height in pixels
     */
    @Override
    public void resize(int w, int h) {
        viewport.update(w, h);
    }

    /**
     * Called every frame: handles pause input, updates gameplay, and renders the
     * maze, entities, and HUD.
     *
     * @param delta elapsed time since the last frame, in seconds
     */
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
        String levelText = (level + 1) + "/" + LevelRegistry.count();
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
            drawItemOnRow(key, keyTexture, row);
            drawItemOnRow(potion, potionTexture, row);
            drawItemOnRow(speedBoost, speedBoostTexture, row);
            for (Enemy e : enemies) {
                if (e.row(maze.tileHeight()) == row) e.draw(batch);
            }
            if (row == feetRow) player.draw(batch);
            maze.drawRow(batch, row);
        }

        drawGateArrow();
        batch.end();
    }

    /**
     * Draws an uncollected item if its center tile row matches {@code row}.
     *
     * @param item    pickup to draw (may be {@code null})
     * @param texture sprite texture for the item
     * @param row     tile row currently being rendered
     */
    private void drawItemOnRow(Item item, Texture texture, int row) {
        if (item != null && !item.isCollected() && (int) (item.centerY() / maze.tileHeight()) == row) {
            batch.draw(texture, item.getX(), item.getY(), item.getWidth(), item.getHeight());
        }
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

        batch.setColor(1f, 1f, 1f, 0.7f);
        // x, y, rotation center (bottom middle), width, height, scale x, scale y, rotation
        batch.draw(arrowRegion,
            playerX - size / 2f, player.y + Player.H + 2f,
            size / 2f, 0f, size, size, 1f, 1f, rotation);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Advances game logic by one frame: run timer, player, enemies, traps, saws,
     * item pickups, death check, and exit check.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    private void updateGame(float dt) {
        game.runTimer().update(dt);
        player.update(dt);
        updateEnemies(dt);
        updateTraps(dt);
        for (Saw s : maze.saws) {
            if (player.hitsFeet(s) && player.takeDamage()) {
                trapDamageSound.play(game.audio().sfxVolume() * 0.8f);
            }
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

    /**
     * Updates all enemies and applies contact damage (with attack SFX) when an
     * enemy gets within attack range of the player.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    private void updateEnemies(float dt) {
        for (Enemy enemy : enemies) {
            enemy.update(dt, player.x, player.y, player.isSpeedBoosted());
            if (enemy.distanceTo(player.x, player.y) < 24f && player.takeDamage()) {
                chirgeonAttackSound.play(game.audio().sfxVolume() * 0.8f);
            }
        }
    }

    /**
     * Updates all spike traps and applies damage (with trap SFX) if an active
     * trap hits the player.
     *
     * @param dt elapsed time since the last frame, in seconds
     */
    private void updateTraps(float dt) {
        float feetX = player.feetX();
        float feetY = player.feetY();
        for (Trap trap : maze.traps) {
            boolean hit = trap.update(dt, feetX, feetY,
                Player.HITBOX_WIDTH, Player.HITBOX_HEIGHT, !player.isDead());
            if (hit && player.takeDamage()) { // traps use the same damage property as enemies
                trapDamageSound.play(game.audio().sfxVolume() * 0.8f);
            }
        }
    }

    /** libGDX calls this when the window is minimized. */
    @Override
    public void pause() {
        paused = true;
        saveProgress();
        if (player != null) player.stopFootsteps();
    }

    /** Clears the minimized pause flag when the window regains focus. */
    @Override
    public void resume() {
        paused = false;
    }

    /**
     * Returns the 0-based level index currently loaded by this screen.
     *
     * @return level index in {@link LevelRegistry}
     */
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

    /** Checks proximity to key, health potion, and speed boost pickups and applies their effects. */
    private void collectItems() {
        if (key != null && !key.isCollected() && isNearPlayer(key.centerX(), key.centerY())) {
            key.collect();
            keyCollectSound.play(game.audio().sfxVolume() * 0.95f);
        }
        // The potion is only used if the player is missing at least one life.
        if (potion != null && !potion.isCollected() && isNearPlayer(potion.centerX(), potion.centerY())
            && player.getLives() < Player.MAX_LIVES) {
            potion.collect();
            player.heal();
            healthPotionSound.play(game.audio().sfxVolume() * 0.9f);
        }
        if (speedBoost != null && !speedBoost.isCollected() && isNearPlayer(speedBoost.centerX(), speedBoost.centerY())) {
            speedBoost.collect();
            player.applySpeedBoost();
        }
    }

    /**
     * Checks whether the given point is within 24 pixels of the player's center.
     *
     * @param x point x-coordinate in world pixels
     * @param y point y-coordinate in world pixels
     * @return {@code true} if the point is within pickup distance of the player
     */
    private boolean isNearPlayer(float x, float y) {
        float dx = player.x + Player.W / 2 - x;
        float dy = player.y + Player.H / 2 - y;
        return dx * dx + dy * dy < 24f * 24f; // comparing squares avoids Math.sqrt
    }

    /** If the player has the key and stands on the exit, go to the next level. */
    private void checkExit() {
        if (key == null || !key.isCollected()) return;
        if (maze.exitArea == null) return;

        if (player.hitsFeet(maze.exitArea)) {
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
        if (enemySheet != null) enemySheet.dispose();
        if (sawTexture != null) sawTexture.dispose();
        if (potionTexture != null) potionTexture.dispose();
        if (speedBoostTexture != null) speedBoostTexture.dispose();
        if (chirgeonAttackSound != null) chirgeonAttackSound.dispose();
        if (healthPotionSound != null) healthPotionSound.dispose();
        if (keyCollectSound != null) keyCollectSound.dispose();
        if (trapDamageSound != null) trapDamageSound.dispose();
    }
}
