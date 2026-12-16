package entities;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TmxToProperties {

    static final String DIR = "assets/";
    static final String[] LEVELS = {"level1", "level2", "level3"};

    static final long GID_MASK = 0x1FFFFFFFL;
    static final long FLIP_H = 0x80000000L, FLIP_V = 0x40000000L, FLIP_D = 0x20000000L;

    public static void main(String[] args) {
        for (String level : LEVELS) {
            try {
                convert(DIR + level + ".tmx");
                System.out.println("Converted " + level);
            } catch (Exception e) {
                System.err.println("Failed " + level + ": " + e);
            }
        }
    }

    static void convert(String in) throws Exception {
        String outPath = in.replace(".tmx", ".properties");
        Map<String, String> out = new LinkedHashMap<>();
        Element map = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(new File(in)).getDocumentElement();

        int w = Integer.parseInt(map.getAttribute("width"));
        int h = Integer.parseInt(map.getAttribute("height"));
        out.put("map.width", String.valueOf(w));
        out.put("map.height", String.valueOf(h));
        out.put("map.tilewidth", map.getAttribute("tilewidth"));
        out.put("map.tileheight", map.getAttribute("tileheight"));

        // tilesets
        NodeList ts = map.getElementsByTagName("tileset");
        out.put("tileset.count", String.valueOf(ts.getLength()));
        for (int i = 0; i < ts.getLength(); i++) {
            Element t = (Element) ts.item(i);
            out.put("tileset." + i + ".firstgid", t.getAttribute("firstgid"));
            out.put("tileset." + i + ".source", t.getAttribute("source"));
        }

        // tile layers
        NodeList layers = map.getElementsByTagName("layer");
        List<String> names = new ArrayList<>();
        for (int i = 0; i < layers.getLength(); i++) {
            Element layer = (Element) layers.item(i);
            String name = layer.getAttribute("name");
            names.add(name);
            String p = "layer." + name + ".";

            addProperties(layer, p, out);

            String csv = layer.getElementsByTagName("data").item(0)
                .getTextContent().replaceAll("\\s+", "");
            String[] cells = csv.split(",");
            if (cells.length != w * h) {
                throw new IllegalStateException(name + ": expected " + (w * h) + " got " + cells.length);
            }

            StringBuilder gids = new StringBuilder();
            StringBuilder flips = new StringBuilder();
            boolean anyFlip = false;
            for (int k = 0; k < cells.length; k++) {
                long raw = Long.parseLong(cells[k]);
                int flip = flipOf(raw);
                if (flip != 0) anyFlip = true;
                if (k > 0) {
                    gids.append(',');
                    flips.append(',');
                }
                gids.append(raw & GID_MASK);
                flips.append(flip);
            }
            out.put(p + "data", gids.toString());
            if (anyFlip) out.put(p + "flips", flips.toString());
        }
        out.put("layer.names", String.join(",", names));

        // objects (running index, because ids/names are duplicated)
        NodeList objs = map.getElementsByTagName("object");
        out.put("object.count", String.valueOf(objs.getLength()));
        String[] attrs = {"name", "type", "x", "y", "width", "height"};
        for (int i = 0; i < objs.getLength(); i++) {
            Element o = (Element) objs.item(i);
            String p = "object." + i + ".";
            for (String a : attrs) {
                if (o.hasAttribute(a)) out.put(p + a, o.getAttribute(a));
            }
            if (!o.hasAttribute("type") && o.hasAttribute("class")) {
                out.put(p + "type", o.getAttribute("class"));
            }
            addProperties(o, p, out);
        }

        // Write key=value lines in order, escaping special characters so Properties.load() reads them back correctly.
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outPath), StandardCharsets.UTF_8))) {
            for (Map.Entry<String, String> entry : out.entrySet()) {
                writer.write(escape(entry.getKey(), true));
                writer.write('=');
                writer.write(escape(entry.getValue(), false));
                writer.newLine();
            }
        }
    }

    static void addProperties(Element parent, String prefix, Map<String, String> out) {
        NodeList props = parent.getElementsByTagName("property");
        for (int j = 0; j < props.getLength(); j++) {
            Element pr = (Element) props.item(j);
            out.put(prefix + pr.getAttribute("name"), propertyValue(pr));
        }
    }

    static int flipOf(long raw) {
        int flip = 0;
        if ((raw & FLIP_H) != 0) flip += 1;
        if ((raw & FLIP_V) != 0) flip += 2;
        if ((raw & FLIP_D) != 0) flip += 4;
        return flip;
    }

    static String propertyValue(Element pr) {
        return pr.hasAttribute("value") ? pr.getAttribute("value") : pr.getTextContent();
    }

    static String escape(String text, boolean isKey) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') sb.append("\\\\");
            else if (c == '\n') sb.append("\\n");
            else if (c == '\r') sb.append("\\r");
            else if (isKey && (c == '=' || c == ':' || c == ' ')) sb.append('\\').append(c);
            else sb.append(c);
        }
        return sb.toString();
    }
}
