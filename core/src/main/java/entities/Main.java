package entities;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import display.DisplaySettings;
import entities.menu.*;

/**
 * The start of the game. It switches between all screens: main menu, level
 * select, settings, pause, game over, victory, and the game itself ({@link GameScreen}).
 *
 * <p>The music (AudioManager) and save file (SaveData) are made once here and
 * shared by all screens, so the music keeps playing when the screen changes.</p>
 */

public class Main extends Game {
    // This class is the controller / traffic cop of the entire game
    // extends game: Game is a libGDX class that holds one active Screen at a time (e.g., MenuScreen, GameScreen, PauseScreen).
    // When libGDX calls Main.render(), super.render() automatically forwards it to the active screen's render(delta).

    private AudioManager audio;
    private SaveData save;
    // Why do audio and save live in Main (not in each screen)? Because Main lives for the entire lifetime of the app.
    // Keeping AudioManager here means music keeps playing smoothly across menu transitions instead of restarting on every scree
    private Screen pending; // the screen we switch to at the start of the next frame,
    // "What is a frame?"
    //A video game works like a flipbook: it erases the screen and redraws everything about 60 times per second (60 FPS)
    //1 frame = 1 single call to Main.render() (which updates positions and draws one picture to the screen).
    // at the start of the next frame" simply means: on the very next call to Main.render() (~16 milliseconds later).

    private GameScreen pausedGame; // kept alive in RAM while paused so CONTINUE resumes it

    // Number of the level being played, or -1 when we are in a menu.
    // 0,1,2 are levels, -1 when we are in a menu
    // Notice: showGameOver() intentionally does not reset currentLevel to -1, so the RETRY button knows which level to restart!
    private int currentLevel = -1;



    private RunTimer runTimer;

    /** Creates the game instance; libGDX invokes {@link #create()} once the window is ready. */
    public Main() {
    }

    /**
     * Returns the shared speedrun timer for the active game session.
     *
     * @return the shared {@link RunTimer} instance
     */
    public RunTimer runTimer() {return runTimer;}

    /** Persists the current run timer elapsed time and validity flag to disk. */
    public void persistRun(){
        save.saveRun(runTimer.elapsed(), runTimer.isValid());
    }




    /**
     * Initializes display settings, audio, save data, and the run timer when
     * the desktop window opens, then queues the main menu.
     */
    @Override
    public void create() { // runs once when the window opens
        DisplaySettings.load(); // apply saved resolution / fullscreen settings
        audio = new AudioManager(); // load saved audio volumes
        save = new SaveData();// load progress file
        runTimer = new RunTimer();
        runTimer.load(save.runTime(), save.runValid());

        showMenu(); // queues new MenuScreen(this). Notice: this—Main passes a reference to itself into every screen
        // so screens can call game.showSettings(), game.audio(), game.save(), etc.
    }

    /**
     * Returns the shared audio manager used for music and SFX volumes.
     *
     * @return the shared {@link AudioManager}
     */
    public AudioManager audio() { return audio; }

    /**
     * Returns the shared save-data handler for level progress and leaderboard entries.
     *
     * @return the shared {@link SaveData}
     */
    public SaveData save() { return save; }

    // ---------- going to other screens ----------

    /** Resets {@code currentLevel} to {@code -1} and queues {@link MenuScreen}. */
    public void showMenu() {
        currentLevel = -1;
        queue(new MenuScreen(this)); // clarifying:
        /*
            Think of Main as the TV remote control (it controls switching channels/screens, audio volume, and save files).
             When Main creates a MenuScreen: queue(new MenuScreen(this));
            Here, this means "this Main object itself". MenuScreen receives it in its constructor (public MenuScreen(Main game)) and stores it in a field called game.
            Why? Because MenuScreen is just a menu—on its own it cannot switch screens or access AudioManager. Because it holds a reference to game (which is Main), when you click the SETTINGS button, MenuScreen can say:
            game.showSettings(); // "Hey Main, please switch the screen to SettingsScreen!"
         */
    }

    /** Queues {@link LeaderboardScreen} to display the fastest recorded runs. */
    public void showLeaderboard() {
        queue(new LeaderboardScreen(this));
    }

    /** Resets {@code currentLevel} to {@code -1} and queues {@link LevelSelectScreen}. */
    public void showLevelSelect() {
        currentLevel = -1;
        queue(new LevelSelectScreen(this));
    }

    /** Queues {@link SettingsScreen} opened from the main menu. */
    public void showSettings() {
        showSettings(false);
    }

    /**
     * Queues {@link SettingsScreen}.
     *
     * @param fromPause {@code true} if opened from {@link PauseScreen} so {@code ESC} resumes gameplay
     */
    public void showSettings(boolean fromPause) {
        queue(new SettingsScreen(this, fromPause));
    }

    /**
     * Opens the game-over screen after the player dies.
     * Keeps {@code currentLevel} unchanged so the {@code RETRY} button can restart it.
     */
    public void showGameOver() {
        queue(new GameOverScreen(this));
    }

    /** Opens the victory screen after the player finishes the final level. */
    public void showGameWin() {
        float time = runTimer.elapsed();
        boolean counted = runTimer.isValid();
        int rank = counted ? save.addTime(time) : -1;
        runTimer.clear();          // the run is over, CONTINUE must not resume it
        persistRun();
        queue(new GameWinScreen(this, time, counted, rank));
    }

    /**
     * Pauses the active {@link GameScreen} without disposing it and opens {@link PauseScreen}.
     * Keeping the screen in {@code pausedGame} freezes all level state in memory.
     */
    public void pauseGame() {
        if (getScreen() instanceof GameScreen) {
            // instanceof + casting :
            // getScreen() returns the general interface type Screen.
            // We check instanceof GameScreen to be safe, then cast it to (GameScreen) so we can store it in pausedGame.
            pausedGame = (GameScreen) getScreen();
            queue(new PauseScreen(this));
        }
    }

    /**
     * Resumes the previously paused {@link GameScreen}, if one exists.
     */

    public void resumeGame() {
        if (pausedGame == null) return; // normally this method isn't called when you are just casually playing the game
        // resumeGame method is only called when we click Continue or press Esc in pause screen
        // pausedGame == null return is just a defense guard so if any code accidentally called resumeGame
        // it goes back without any crashes or NullPointerException

        // Clear pausedGame before queueing so render() knows this screen is active again
        // and properly disposes the PauseScreen we are leaving.
        GameScreen resume = pausedGame;
        pausedGame = null;
        currentLevel = resume.level();
        queue(resume);

        // Subtle line! Why do we copy pausedGame to resume and set pausedGame = null before calling queue(resume)?
        // Look at render(), checks old != pausedGame to decide whether to dispose the screen we're leaving.
        // When resuming, old is PauseScreen, and clearing pausedGame ensures our state is clean and GameScreen is active again
        // rather than "paused".
    }

    /** Disposes the stored paused {@link GameScreen} when starting a fresh level. */
    private void discardPausedGame() {
        // if you went to the menu and pressed start game instead of continue this method disposes the abandoned pausedGame
        // so it doesn't leak GPU memory.
        // Starting, continuing, and advancing levels (Lines 98–150)
        if (pausedGame != null) {
            pausedGame.dispose();
            pausedGame = null;
        }
    }

    /** "START GAME" button: starts from level 1. */
    public void startNewGame() {
        runTimer.restart();
        persistRun();
        startLevel(0);
    }

    /**
     * Starts a level chosen from {@link LevelSelectScreen}.
     * Resets the run timer and marks the run unranked unless Level 1 (index {@code 0})
     * was selected, then persists the timer and loads the level.
     *
     * @param index 0-based level index in {@link LevelRegistry}
     */
    public void startFromLevelSelect(int index) {
        runTimer.restart();                    // clock back to 0 on every pick
        if (index != 0) runTimer.invalidate(); // level 2 or 3 = practice, not ranked
        persistRun();
        startLevel(index);
    }

    /**
     * "CONTINUE" button: resumes the paused game if one is in progress,
     * otherwise opens the last level the player played (restoring saved progress).
     */
    public void continueGame() {
        if (pausedGame != null) {
            resumeGame();
            return;
        }
        openLevel(save.lastLevel());
    }

    /**
     * Starts level number {@code index} from the beginning and saves it for "CONTINUE".
     * Any previously paused run or saved mid-level progress is cleared before loading.
     *
     * @param index 0-based level index in {@link LevelRegistry}
     */

    public void startLevel(int index) {
        if (!LevelRegistry.isValid(index)) return; // validates index
        save.clearProgress(); // wipes mid-level checkpoints so we start fresh
        openLevel(index); // open the level (also clears any paused game state)
    }

    /**
     * Disposes any paused level, records the started level in save data, and
     * queues a new {@link GameScreen} for {@code index}. Ignores invalid indices.
     *
     * @param index 0-based level index in {@link LevelRegistry}
     */
    private void openLevel(int index) {
        if (!LevelRegistry.isValid(index)) return; // no matter who calls this method we always verify the level is valid
        discardPausedGame();
        currentLevel = index; // set current level
        save.recordStarted(index); // save lastlevel
        queue(new GameScreen(this, LevelRegistry.get(index).file, index));
    }

    /**
     * Returns the 0-based index of the currently active level, or {@code -1} when in a menu.
     *
     * @return current level index, or {@code -1}
     */
    public int currentLevel() { return currentLevel; }

    /**
     * Advances to the next level in {@link LevelRegistry}, or opens
     * {@link GameWinScreen} if the player just completed the final level.
     */
    public void nextLevel() {
        // Level 1 (0) -> Level 2 (1) -> Level 3 (2) -> no Level 4 (3), so show GameWinScreen.
        if (currentLevel >= 0 && LevelRegistry.isValid(currentLevel + 1)) startLevel(currentLevel + 1); // check if currentlevel + 1 is valid
        else showGameWin(); // if its neither 0,1 or 2, then it means its which is not a valid level so it means we complated all 3 levels which is GameWin
        /*
          So in nextLevel():
          • Finish Level 1 (currentLevel = 0) → 0 + 1 = 1 (valid) → starts Level 2.
          • Finish Level 2 (currentLevel = 1) → 1 + 1 = 2 (valid) → starts Level 3.
          • Finish Level 3 (currentLevel = 2) → 2 + 1 = 3 (not valid!) → hits else → showGameWin()!
         */
    }

    // ---------- Safe Screen Switching ----------

    /**
     * We do not switch screens right away. A button click happens inside the
     * old screen's render(), and deleting that screen while it is still
     * drawing would crash. So we remember the new screen and switch in render().
     */

    /*

    "What does queue() / pending / old actually do? And how does if (pending != null) pending.dispose() solve 'two requests in one frame'?"

      Think of pending as a waiting room holding the next screen until the current frame finishes.
      Trace clicking SETTINGS on MenuScreen:
      1. Frame 100: Main.render() runs → pending is null → calls MenuScreen.render().
          • Inside MenuScreen.render(), you click SETTINGS → calls game.showSettings() → calls queue(new SettingsScreen(this)).
          • queue() does not switch screens yet! It just puts SettingsScreen into the waiting room (pending = next).
          • MenuScreen.render() finishes Frame 100 safely.
      2. Frame 101: Main.render() starts again. Now pending != null!
          • Screen old = getScreen(); → old is MenuScreen (the screen we are leaving).
          • setScreen(pending); → active screen switches to SettingsScreen (the screen we are entering).
          • pending = null; → waiting room is empty again.
          • if (old != null && old != pausedGame) old.dispose(); → MenuScreen is completely done drawing, so we safely free its GPU memory!
          • super.render(); → draws SettingsScreen!

      Now, what if TWO requests happen in the same Frame 100? (e.g., queue(screenA) then queue(screenB) before Frame 101 starts):

      • Note that new ScreenA() already allocated a SpriteBatch and BitmapFont in its constructor!
      • When queue(screenB) runs, pending still holds screenA. If we just overwrote pending = screenB, screenA would be forgotten forever with its GPU memory leaked!
      • So if (pending != null) pending.dispose(); cleans up screenA first, then sets pending = screenB → "last one wins" with zero memory leaks.
     */

    /**
     * Schedules {@code next} to become the active screen at the start of the
     * next frame. Disposes any previously queued screen so GPU resources are not leaked.
     *
     * @param next screen to switch to on the next call to {@link #render()}
     */
    private void queue(Screen next) {
        if (pending != null) pending.dispose(); // two requests in one frame: the last one wins
        pending = next;
    }

    // ---------- libGDX methods ----------

    // Suppose you are on MenuScreen and you click Start Game, that click is detected inside MenuScreen.render()
    // if startNewGame() immediatly switched screens and disposed MenuScreen,
    // we would be destroying MenuScreen's SpriteBatch/BitmapFont while MenuScreen.render() hasn't finished yet → crash!
    // instead queue() stores next in pending (and if 2 clicks somehow happened in one frame disposes the first unused pending)

    /**
     * Applies any pending screen switch (updating background music and disposing
     * the previous screen unless paused), then renders the active screen.
     */
    @Override
    public void render() {
        // At the start of next frame, Main.render() runs:
        if (pending != null) {
            Screen old = getScreen();
            // we use these if else statements to determine which part fo the game we are in to select proper music
            if (pending instanceof GameScreen) audio.playMusic(AudioManager.GAME_MUSIC); // pick the game music
            else if (pending instanceof PauseScreen) audio.playMusic(AudioManager.PAUSE_MUSIC); // pick pause screen music
            else audio.playMusic(AudioManager.MENU_MUSIC); // pick menu music
            setScreen(pending); // calls hide() on the old screen and show() on the new one
            pending = null; // clear pending
            // Do not dispose the old screen if we just tucked it into pausedGame to resume later.
            if (old != null && old != pausedGame) old.dispose(); // -> MenuScreen is completely done drawing, so we safely free its GPU memory!
        }
        super.render(); // draws the newly active current screen
    }

    /** Frees the active screen, any paused or pending screens, shared shadow texture, and audio resources. */
    @Override
    public void dispose() { // cleanup, closes everything
        Screen current = getScreen();
        super.dispose();
        Shadow.dispose();
        if (current != null) current.dispose();
        // Avoid double-disposing if pausedGame happens to also be the current screen.
        if (pausedGame != null && pausedGame != current) pausedGame.dispose();
        if (pending != null) pending.dispose();
        if (audio != null) audio.dispose();
    }

        /*
           "Why do we need dispose(), and why is SpriteBatch so important?"
          In Java, normal objects (like String, int, Key) live in Java RAM, and Java's Garbage Collector automatically deletes them when you're done.

          However, libGDX graphics & audio objects (SpriteBatch, Texture, BitmapFont, TiledMap, Sound, Music) allocate memory directly on your graphics card (GPU) / native C++ memory, which Java's Garbage Collector cannot touch!
          • SpriteBatch is like your GPU drawing engine/paintbrush—it batches images and text together and sends them to OpenGL to draw on screen. Every UiScreen creates its own SpriteBatch and BitmapFont.
          • Why dispose() matters: If you switch screens 50 times without calling old.dispose(), you leave 50 dead SpriteBatches and fonts stuck in GPU memory (memory leak).
          • Why you can't dispose() mid-frame: If MenuScreen is halfway through drawing with its SpriteBatch and you call dispose() on it right then, the GPU paintbrush is destroyed while MenuScreen is still holding it → crash!
         */

    /*
        In a typical desktop setup (with a 60Hz monitor and VSync enabled), libGDX runs a continuous while loop behind the scenes that executes Main.render() roughly 60 times every second (~every 16.6 milliseconds).
        Inside each of those 60 ticks, the active screen's render(float delta) method typically runs two distinct phases:
        Update (Logic): Moves the player (x += velocity * delta), checks collisions, advances animations, and checks if a button was clicked.
        Draw (Graphics): Clears the entire frame buffer to a solid color (essentially wiping the canvas completely blank), then redraws the background, tiles, enemies, player, and UI from scratch on top of it.
        Because your GPU handles this via double buffering—drawing the entire next frame onto a hidden back-buffer while your monitor displays the completed front-buffer, then swapping them instantaneously—your eyes perceive continuous motion rather than flickering.
     */
}
