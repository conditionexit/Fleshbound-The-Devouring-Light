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
    protected final Main game;
    private final String title;
    private String subtitle;
    private final Array<MenuItem> items = new Array<>();
    private int dragging = -1; // index of the slider being dragged, -1 if none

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

    public UiScreen(Main game, String title) {
        this.game = game;
        this.title = title;
        font.getData().setScale(2);
    }

    protected void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    protected void addButton(String text, Runnable action) {
        addButton(text, true, action);
    }

    /** A disabled button is grey and cannot be clicked (used for locked levels). */
    protected void addButton(String text, boolean enabled, Runnable action) {
        MenuItem item = new MenuItem();
        item.label = text;
        item.enabled = enabled;
        item.action = action;
        items.add(item);
    }

    /** Adds a non-clickable text row (grey). */
    protected void addLabel(String text) {
        addButton(text, false, null);
    }

    /** Clears all menu rows so a screen can rebuild its labels in place. */
    protected void clearItems() {
        items.clear();
        dragging = -1;
    }

    /** Adds a slider. The id is passed to getSliderValue / setSliderValue. */
    protected void addSlider(String text, int sliderId) {
        MenuItem item = new MenuItem();
        item.label = text;
        item.sliderId = sliderId;
        items.add(item);
    }

    /** Screens with sliders override this to say where the slider is (0 to 1). */
    protected float getSliderValue(int sliderId) {
        return 0;
    }

    /** Screens with sliders override this to use the new value (0 to 1). */
    protected void setSliderValue(int sliderId, float value) {
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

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

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
