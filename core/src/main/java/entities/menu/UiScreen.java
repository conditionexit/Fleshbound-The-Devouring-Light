package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import entities.Main;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public class UiScreen extends ScreenAdapter {
    protected final Main game;
    private final String title;
    private final Array<MenuItem> items = new Array<>();
    private int dragging = -1;

    // A row is either a button or a volume slider.
    private static class MenuItem {
        Supplier<String> label;
        boolean enabled = true;
        Runnable action;
        DoubleSupplier value;
        DoubleConsumer setValue;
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

    protected void addButton(String text, Runnable action) {
        addButton(text, true, action);
    }

    protected void addButton(String text, boolean enabled, Runnable action) {
        MenuItem item = new MenuItem();
        item.label = () -> text;
        item.enabled = enabled;
        item.action = action;
        items.add(item);
    }

    protected void addButton(Supplier<String> label, Runnable action) {
        MenuItem item = new MenuItem();
        item.label = label;
        item.action = action;
        items.add(item);
    }

    protected void addSlider(String label, DoubleSupplier value,
                             DoubleConsumer setValue, Runnable save) {
        MenuItem item = new MenuItem();
        item.label = () -> label;
        item.action = save;
        item.value = value;
        item.setValue = setValue;
        items.add(item);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        if (!(this instanceof MenuScreen) && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.showMenu();
            return;
        }
        Gdx.gl.glClearColor(0.05f, 0.05f, 0.08f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        batch.setProjectionMatrix(viewport.getCamera().combined);

        float sliderValue = Math.max(0, Math.min(1, (mouse.x - 320) / 200));
        if (dragging != -1) {
            MenuItem item = items.get(dragging);
            if (Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
                item.setValue.accept(sliderValue);
            } else {
                item.action.run();
                dragging = -1;
            }
        }

        batch.begin();
        font.setColor(1, 1, 1, 1);
        font.draw(batch, title, 100, 440);
        int clicked = -1;
        for (int i = 0; i < items.size; i++) {
            MenuItem item = items.get(i);
            float y = 350 - i * 48;
            boolean hover = mouse.x >= 100 && mouse.x <= 540
                && mouse.y >= y - 30 && mouse.y <= y + 10;
            if (!item.enabled) font.setColor(0.4f, 0.4f, 0.4f, 1);
            else if (hover) font.setColor(1, 0.8f, 0.3f, 1);
            else font.setColor(1, 1, 1, 1);
            font.draw(batch, item.label.get(), 100, y);
            if (item.value != null) {
                font.draw(batch, "[----------------]", 320, y);
                float value = (float) item.value.getAsDouble();
                font.draw(batch, "|", 320 + value * 200, y);
                font.draw(batch, Math.round(value * 100) + "%", 550, y);
            }
            if (item.enabled && hover && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                if (item.value != null) {
                    dragging = i;
                    item.setValue.accept(sliderValue);
                } else {
                    clicked = i;
                }
            }
        }
        batch.end();

        if (clicked != -1) items.get(clicked).action.run();
    }

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
