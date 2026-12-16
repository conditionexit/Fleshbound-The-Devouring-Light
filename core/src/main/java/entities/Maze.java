package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.maps.tiled.tiles.AnimatedTiledMapTile;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.XmlReader;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.Properties;

/**
 * One level, loaded from a .properties file (converted from a Tiled .tmx map).
 *
 * <p>The map has four layers: "ground", "walls", "decor" and "objects".
 * The objects layer tells us where the player, enemies, key, potion, traps
 * and exit are. This class also answers "is there a wall here?" and draws
 * the map.</p>
 *
 * @author Fuad Jafarli (with Mahammad and Yusif)
 */
public class Maze {
    private TiledMap map;
    private OrthogonalTiledMapRenderer renderer;
    private TiledMapTileLayer walls, decor;
    private int[] groundLayers;          // the renderer wants an array of layer numbers
    private final Sprite tileSprite = new Sprite();

    /** False if the map file could not be loaded. */
    private boolean loaded;

    public final Vector2 playerSpawn = new Vector2();
    public final Array<Vector2> enemySpawns = new Array<>();
    final Array<Trap> traps = new Array<>();
    final Array<Saw> saws = new Array<>();
    public Vector2 keySpawn;             // null if the map has no key
    public Vector2 potionSpawn;// null if the map has no potion
    public Vector2 speedBoostSpawn;// null if the map has no speed power-up
    public Rectangle exitArea;           // null if the map has no exit

    /**
     * Loads the map from a .properties file made by {@link TmxToProperties}.
     * If loading fails, the error is printed and {@link #isLoaded()} returns false.
     *
     * @param levelFile name of the level in the assets folder. "level1.tmx" and
     *                  "level1.properties" both load level1.properties.
     */
    public Maze(String levelFile) {
        String file = levelFile.replaceAll("\\.tmx$", ".properties");
        map = new TiledMap();
        Array<Texture> textures = new Array<>();
        map.setOwnedResources(textures);

        try {
            Properties p = new Properties();
            try (Reader reader = Gdx.files.internal(file).reader("UTF-8")) {
                p.load(reader);
            }

            int width = intOf(p, "map.width");
            int height = intOf(p, "map.height");
            int tileW = intOf(p, "map.tilewidth");
            int tileH = intOf(p, "map.tileheight");

            for (int i = 0; i < intOf(p, "tileset.count"); i++) {
                String k = "tileset." + i + ".";
                loadTileset(p.getProperty(k + "source"), intOf(p, k + "firstgid"), textures);
            }

            for (String layerName : p.getProperty("layer.names").split(",")) {
                map.getLayers().add(loadLayer(p, layerName, width, height, tileW, tileH));
            }

            renderer = new OrthogonalTiledMapRenderer(map);
            walls = (TiledMapTileLayer) map.getLayers().get("walls");
            decor = (TiledMapTileLayer) map.getLayers().get("decor");
            groundLayers = new int[]{map.getLayers().getIndex("ground")};

            if (walls == null || decor == null || groundLayers[0] < 0) {
                throw new IllegalArgumentException("Missing ground, walls or decor layer");
            }

            loadObjects(p, height * tileH);
            loaded = true;
        } catch (IOException | RuntimeException e) {
            // Missing or broken level file: print the error, GameScreen will show a black screen.
            loaded = false;
            Gdx.app.error("Maze", "Could not load map: " + file, e);
        }
    }

    private static int intOf(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Missing key: " + key);
        return Integer.parseInt(value.trim());
    }

    private static float floatOf(Properties p, String key) {
        return Float.parseFloat(p.getProperty(key, "0"));
    }

    /** Finds an image path written relative to its .tsx file, including "../" parts. */
    private static FileHandle imageFile(FileHandle tsx, String relative) {
        String full = tsx.parent().path();
        full = full.isEmpty() ? relative : full + "/" + relative;
        ArrayDeque<String> parts = new ArrayDeque<>();
        for (String part : full.replace('\\', '/').split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..") && !parts.isEmpty() && !parts.peekLast().equals("..")) parts.removeLast();
            else parts.addLast(part);
        }
        return Gdx.files.internal(String.join("/", parts));
    }

    private static Texture loadTexture(FileHandle file, Array<Texture> textures) {
        Texture texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(texture);
        return texture;
    }

    /** Reads one .tsx tileset: its pictures, its tiles and its animations. */
    private void loadTileset(String source, int firstGid, Array<Texture> textures) {
        FileHandle file = Gdx.files.internal(source);
        XmlReader.Element root = new XmlReader().parse(file);

        TiledMapTileSet set = new TiledMapTileSet();
        set.setName(root.getAttribute("name", ""));
        set.getProperties().put("firstgid", firstGid);

        float offsetX = 0, offsetY = 0;
        XmlReader.Element offset = root.getChildByName("tileoffset");
        if (offset != null) {
            offsetX = offset.getIntAttribute("x", 0);
            offsetY = -offset.getIntAttribute("y", 0);
        }

        XmlReader.Element sheet = root.getChildByName("image");
        if (sheet != null) {
            // One big picture cut into a grid of tiles.
            Texture texture = loadTexture(imageFile(file, sheet.getAttribute("source")), textures);
            int tw = root.getIntAttribute("tilewidth", 0);
            int th = root.getIntAttribute("tileheight", 0);
            int margin = root.getIntAttribute("margin", 0);
            int spacing = root.getIntAttribute("spacing", 0);

            int id = firstGid;
            for (int y = margin; y + th <= texture.getHeight(); y += th + spacing) {
                for (int x = margin; x + tw <= texture.getWidth(); x += tw + spacing) {
                    addTile(set, id++, new TextureRegion(texture, x, y, tw, th), offsetX, offsetY);
                }
            }
        }

        // Tilesets where every tile is its own picture.
        for (XmlReader.Element t : root.getChildrenByName("tile")) {
            XmlReader.Element image = t.getChildByName("image");
            if (image == null) continue;
            Texture texture = loadTexture(imageFile(file, image.getAttribute("source")), textures);
            TextureRegion region = new TextureRegion(texture,
                t.getIntAttribute("x", 0), t.getIntAttribute("y", 0),
                t.getIntAttribute("width", texture.getWidth()),
                t.getIntAttribute("height", texture.getHeight()));
            addTile(set, firstGid + t.getIntAttribute("id"), region, offsetX, offsetY);
        }

        // Animations are built last, because their frames are the tiles made above.
        IntMap<AnimatedTiledMapTile> animated = new IntMap<>();
        for (XmlReader.Element t : root.getChildrenByName("tile")) {
            XmlReader.Element animation = t.getChildByName("animation");
            if (animation == null) continue;

            Array<StaticTiledMapTile> frames = new Array<>();
            IntArray intervals = new IntArray();
            for (XmlReader.Element f : animation.getChildrenByName("frame")) {
                frames.add((StaticTiledMapTile) set.getTile(firstGid + f.getIntAttribute("tileid")));
                intervals.add(f.getIntAttribute("duration"));
            }
            AnimatedTiledMapTile tile = new AnimatedTiledMapTile(intervals, frames);
            tile.setId(firstGid + t.getIntAttribute("id"));
            animated.put(tile.getId(), tile);
        }
        for (IntMap.Entry<AnimatedTiledMapTile> e : animated) {
            set.putTile(e.key, e.value);
        }

        map.getTileSets().addTileSet(set);
    }

    private static void addTile(TiledMapTileSet set, int id, TextureRegion region, float offsetX, float offsetY) {
        StaticTiledMapTile tile = new StaticTiledMapTile(region);
        tile.setId(id);
        tile.setOffsetX(offsetX);
        tile.setOffsetY(offsetY);
        set.putTile(id, tile);
    }

    private TiledMapTileLayer loadLayer(Properties p, String name, int width, int height, int tileW, int tileH) {
        TiledMapTileLayer layer = new TiledMapTileLayer(width, height, tileW, tileH);
        layer.setName(name);

        String[] gids = p.getProperty("layer." + name + ".data").split(",");
        String flipData = p.getProperty("layer." + name + ".flips");
        String[] flips = flipData == null ? null : flipData.split(",");

        for (int i = 0; i < gids.length; i++) {
            int gid = Integer.parseInt(gids[i]);
            if (gid == 0) continue;

            TiledMapTile tile = map.getTileSets().getTile(gid);
            if (tile == null) throw new IllegalArgumentException("No tile with gid " + gid + " in layer " + name);

            TiledMapTileLayer.Cell cell = new TiledMapTileLayer.Cell();
            cell.setTile(tile);
            applyFlip(cell, flips == null ? 0 : Integer.parseInt(flips[i]));
            // Tiled counts rows from the top, libGDX counts them from the bottom.
            layer.setCell(i % width, height - 1 - i / width, cell);
        }
        return layer;
    }

    private static void applyFlip(TiledMapTileLayer.Cell cell, int flip) {
        boolean h = (flip & 1) != 0, v = (flip & 2) != 0, d = (flip & 4) != 0;
        if (!d) {
            cell.setFlipHorizontally(h);
            cell.setFlipVertically(v);
        } else if (h && v) {
            cell.setFlipHorizontally(true);
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        } else if (h) {
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        } else if (v) {
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_90);
        } else {
            cell.setFlipVertically(true);
            cell.setRotation(TiledMapTileLayer.Cell.ROTATE_270);
        }
    }

    /** Reads the player, enemies, items, traps, saws and exit. */
    private void loadObjects(Properties p, float mapPixelHeight) {
        for (int i = 0; i < intOf(p, "object.count"); i++) {
            String k = "object." + i + ".";
            String name = p.getProperty(k + "name", "");
            String type = p.getProperty(k + "type", "");

            float w = floatOf(p, k + "width");
            float h = floatOf(p, k + "height");
            float x = floatOf(p, k + "x");
            float y = mapPixelHeight - floatOf(p, k + "y");
            boolean tileObject = p.containsKey(k + "gid");
            // In Tiled a rectangle's y is its top edge, but a tile object's y is its bottom edge.
            Rectangle r = new Rectangle(x, tileObject ? y : y - h, w, h);
            float ox = r.x;
            float oy = tileObject ? y : r.y;

            if ("player_spawn".equals(name)) playerSpawn.set(ox, oy);
            if ("enemy".equals(type)) enemySpawns.add(new Vector2(ox, oy));
            if ("key".equals(type)) keySpawn = new Vector2(ox, oy);
            if ("potion".equals(type)) potionSpawn = new Vector2(ox, oy);
            if ("speedboost".equals(type)) speedBoostSpawn = new Vector2(ox, oy);
            if ("trap".equals(type)) traps.add(new Trap(r.x, r.y, r.width, r.height));
            if ("saw".equals(type)) saws.add(new Saw(r.x, r.y, 32));
            if ("exit".equals(name)) exitArea = new Rectangle(r);
        }
    }

    public boolean isLoaded() {
        return loaded;
    }

    // ---------- size ----------

    public float pixelWidth()  { return walls.getWidth()  * walls.getTileWidth(); }
    public float pixelHeight() { return walls.getHeight() * walls.getTileHeight(); }
    public int rows()          { return walls.getHeight(); }
    public float tileHeight()  { return walls.getTileHeight(); }

    // ---------- collision ----------

    /**
     * Returns true if the rectangle is inside the map and touches no wall tile.
     * We only look at the tiles under the rectangle, not every pixel.
     */
    public boolean isAreaFree(float x, float y, float width, float height) {
        // Outside the map counts as a wall.
        if (x < 0 || y < 0 || x + width > pixelWidth() || y + height > pixelHeight()) {
            return false;
        }

        float tw = walls.getTileWidth();
        float th = walls.getTileHeight();

        // Find which tile columns and rows the rectangle covers.
        // The "- 0.001f" stops a rectangle that ends exactly on a tile edge
        // from counting the next tile too.
        int minCol = (int) (x / tw);
        int maxCol = (int) ((x + width - 0.001f) / tw);
        int minRow = (int) (y / th);
        int maxRow = (int) ((y + height - 0.001f) / th);

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                if (walls.getCell(col, row) != null) {
                    return false; // there is a wall tile here
                }
            }
        }
        return true;
    }

    // ---------- drawing ----------

    /** Draws the floor. Call this before batch.begin(), because it uses its own renderer. */
    public void renderGround(OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render(groundLayers);
    }

    /**
     * Draws one row of walls and decorations.
     * GameScreen draws the map row by row so characters can stand behind walls.
     */
    public void drawRow(SpriteBatch batch, int row) {
        drawLayerRow(batch, walls, row);
        drawLayerRow(batch, decor, row);
    }

    /** Draws every tile in one row of a layer, including flipped and rotated tiles. */
    private void drawLayerRow(SpriteBatch batch, TiledMapTileLayer layer, int row) {
        tileSprite.setPackedColor(batch.getPackedColor());
        for (int col = 0; col < layer.getWidth(); col++) {
            TiledMapTileLayer.Cell cell = layer.getCell(col, row);
            if (cell == null) continue; // empty tile

            TextureRegion region = cell.getTile().getTextureRegion();
            tileSprite.setRegion(region);
            tileSprite.setBounds(col * layer.getTileWidth(), row * layer.getTileHeight(),
                region.getRegionWidth(), region.getRegionHeight());

            // In Tiled you can flip or rotate a tile, so we copy that here.
            tileSprite.flip(cell.getFlipHorizontally(), cell.getFlipVertically());
            int rotation = cell.getRotation();
            if (rotation == TiledMapTileLayer.Cell.ROTATE_90) {
                tileSprite.rotate90(false);
            } else if (rotation == TiledMapTileLayer.Cell.ROTATE_180) {
                tileSprite.flip(true, true);
            } else if (rotation == TiledMapTileLayer.Cell.ROTATE_270) {
                tileSprite.rotate90(true);
            }
            tileSprite.draw(batch);
        }
    }

    // ---------- animations ----------

    /**
     * Builds a walking animation from an animated tile in a tileset (made in Tiled).
     *
     * @param tilesetName for example "rekindled" or "chirurgeons"
     * @param localId     number of the animated tile inside that tileset
     */
    public Animation<TextureRegion> animation(String tilesetName, int localId) {
        TiledMapTileSet tileset = map.getTileSets().getTileSet(tilesetName);
        // All tilesets share one numbering, and "firstgid" is where this tileset starts.
        int firstGid = tileset.getProperties().get("firstgid", Integer.class);
        AnimatedTiledMapTile tile = (AnimatedTiledMapTile) tileset.getTile(firstGid + localId);

        Array<TextureRegion> frames = new Array<>();
        for (StaticTiledMapTile frame : tile.getFrameTiles()) {
            frames.add(frame.getTextureRegion());
        }

        float frameTime = tile.getAnimationIntervals()[0] / 1000f; // milliseconds to seconds
        return new Animation<>(frameTime, frames, Animation.PlayMode.LOOP);
    }

    /** Frees the map and its renderer. The map also owns the character pictures. */
    public void dispose() {
        if (map != null) map.dispose();
        if (renderer != null) renderer.dispose();
    }
}
