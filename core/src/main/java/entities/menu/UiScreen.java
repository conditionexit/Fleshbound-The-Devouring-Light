package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import entities.Main;

/**
 * Base class for all menu screens. It draws a title and a list of rows.
 * A row is either a button (click it to run an action) or a slider
 * (drag it to change a volume from 0 to 1).
 *
 * <p>MenuScreen, LevelSelectScreen and SettingsScreen extend this class and
 * only add their rows in their constructor.</p>
 */
public class UiScreen extends ScreenAdapter {
    /** Main game controller shared by all menu screens for navigation and services. */
    protected final Main game;
    private final String title;
    private String subtitle;
    private final Array<MenuItem> items = new Array<>();
    private int dragging = -1; // index of the slider being dragged, -1 if none

    /** One row in a menu screen: either a clickable button, a static label, or a slider. */
    private static class MenuItem {
        String label;
        boolean enabled = true;
        Runnable action;    // what a button does when clicked
        int sliderId = -1;  // -1 means this row is a button, not a slider
    }

    private final FitViewport viewport = new FitViewport(640, 500);
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final Vector2 mouse = new Vector2();

    /**
     * Creates a menu screen with the given heading title and configures its font scale.
     *
     * @param game  main game instance used to switch screens
     * @param title heading text rendered at the top of the menu
     */
    public UiScreen(Main game, String title) {
        this.game = game;
        this.title = title;
        font.getData().setScale(2);
    }

    /**
     * Sets an optional colored subtitle line rendered below the screen title.
     *
     * @param subtitle subtitle text, or {@code null} to hide it
     */
    protected void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    /**
     * Adds an enabled clickable button row to the menu.
     *
     * @param text   button label text
     * @param action callback invoked when the button is clicked
     */
    protected void addButton(String text, Runnable action) {
        addButton(text, true, action);
    }

    /**
     * Adds a button row to the menu. Disabled buttons are drawn in grey and
     * ignore clicks (used for locked levels).
     *
     * @param text    button label text
     * @param enabled {@code true} if the button can be clicked
     * @param action  callback invoked on click, or {@code null} for non-interactive rows
     */
    protected void addButton(String text, boolean enabled, Runnable action) {
        MenuItem item = new MenuItem();
        item.label = text;
        item.enabled = enabled;
        item.action = action;
        items.add(item);
    }

    /**
     * Adds a non-clickable grey text row to the menu.
     *
     * @param text label text to display
     */
    protected void addLabel(String text) {
        addButton(text, false, null);
    }

    /** Clears all menu rows and cancels any active slider drag so a screen can rebuild in place. */
    protected void clearItems() {
        items.clear();
        dragging = -1;
    }

    /**
     * Adds an interactive slider row whose value is read and written through
     * {@link #getSliderValue(int)} and {@link #setSliderValue(int, float)}.
     *
     * @param text     slider label text
     * @param sliderId screen-specific slider identifier (non-negative)
     */
    protected void addSlider(String text, int sliderId) {
        MenuItem item = new MenuItem();
        item.label = text;
        item.sliderId = sliderId;
        items.add(item);
    }

    /**
     * Returns the current value of the given slider. Subclasses with sliders
     * override this method.
     *
     * @param sliderId identifier passed to {@link #addSlider(String, int)}
     * @return slider position in {@code [0, 1]}
     */
    protected float getSliderValue(int sliderId) {
        return 0;
    }

    /**
     * Applies a new slider value after the user clicks or drags a slider.
     * Subclasses with sliders override this method.
     *
     * @param sliderId identifier passed to {@link #addSlider(String, int)}
     * @param value    new clamped slider value in {@code [0, 1]}
     */
    protected void setSliderValue(int sliderId, float value) {
    }

    /**
     * Updates the 640x500 menu viewport when the window is resized.
     *
     * @param width  new window width in pixels
     * @param height new window height in pixels
     */
    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    /**
     * Handles {@code ESC} navigation, mouse hover/clicks, slider dragging, and
     * renders the menu title, subtitle, and rows.
     *
     * @param delta elapsed time since the last frame, in seconds
     */
    @Override
    public void render(float delta) {
        // Escape goes back to the main menu (except on the main menu itself).
        if (!(this instanceof MenuScreen) && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.showMenu();
            return;
        }
        Gdx.gl.glClearColor(0.05f, 0.05f, 0.08f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        // Convert the mouse from window pixels to our 640 x 500 menu coordinates.
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        batch.setProjectionMatrix(viewport.getCamera().combined);

        // The slider bar starts at x = 320 and is 200 pixels long.
        // This turns the mouse x into a value from 0 to 1.
        float sliderValue = MathUtils.clamp((mouse.x - 320) / 200, 0, 1);

        // Keep moving the dragged slider until the mouse button is released.
        if (dragging != -1) {
            if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
                setSliderValue(items.get(dragging).sliderId, sliderValue);
            } else {
                dragging = -1;
            }
        }

        batch.begin();
        font.setColor(1, 1, 1, 1);
        font.draw(batch, title, 100, 440);
        if (subtitle != null) {
            font.setColor(0.82f, 0.18f, 0.20f, 1);
            font.draw(batch, subtitle, 100, 400);
        }
        int clicked = -1;
        for (int i = 0; i < items.size; i++) {
            MenuItem item = items.get(i);
            float y = 350 - i * 48; // each row is 48 pixels lower than the one before
            boolean hover = mouse.x >= 100 && mouse.x <= 540
                && mouse.y >= y - 30 && mouse.y <= y + 10;

            if (!item.enabled) font.setColor(0.4f, 0.4f, 0.4f, 1); // grey
            else if (hover) font.setColor(1, 0.8f, 0.3f, 1);      // yellow
            else font.setColor(1, 1, 1, 1);                       // white
            font.draw(batch, item.label, 100, y);

            boolean isSlider = item.sliderId != -1;
            if (isSlider) {
                float value = getSliderValue(item.sliderId);
                font.draw(batch, "[----------------]", 320, y);
                font.draw(batch, "|", 320 + value * 200, y);
                font.draw(batch, Math.round(value * 100) + "%", 550, y);
            }

            if (item.enabled && hover && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                if (isSlider) {
                    dragging = i;
                    setSliderValue(item.sliderId, sliderValue);
                } else {
                    clicked = i;
                }
            }
        }
        batch.end();

        // Run the button action after drawing, because it may change the screen.
        if (clicked != -1 && items.get(clicked).action != null) {
            items.get(clicked).action.run();
        }
    }

    /** Frees the menu {@link SpriteBatch} and {@link BitmapFont} from GPU memory. */
    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
