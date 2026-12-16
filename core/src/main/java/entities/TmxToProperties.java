package entities;

import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import java.io.*;
import java.util.*;

public class TmxToProperties {

    static final String DIR = "/home/admin_test/Downloads/2dgame/No-Vacancy/assets/";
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

            NodeList props = layer.getElementsByTagName("property");
            for (int j = 0; j < props.getLength(); j++) {
                Element pr = (Element) props.item(j);
                out.put(p + pr.getAttribute("name"), propertyValue(pr));
            }

            String csv = layer.getElementsByTagName("data").item(0)
                .getTextContent().replaceAll("\\s+", "");
            String[] cells = csv.split(",");
            if (cells.length != w * h)
                throw new IllegalStateException(name + ": expected " + (w * h) + " got " + cells.length);

            StringBuilder gids = new StringBuilder(), flips = new StringBuilder();
            boolean anyFlip = false;
            for (int k = 0; k < cells.length; k++) {
                long raw = Long.parseLong(cells[k]);
                int flip = flipOf(raw);
                anyFlip |= flip != 0;
                if (k > 0) { gids.append(','); flips.append(','); }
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
        for (int i = 0; i < objs.getLength(); i++) {
            Element o = (Element) objs.item(i);
            String p = "object." + i + ".";
            for (String a : new String[]{"name", "type", "x", "y", "width", "height"})
                if (o.hasAttribute(a)) out.put(p + a, o.getAttribute(a));

            if (!o.hasAttribute("type") && o.hasAttribute("class"))
                out.put(p + "type", o.getAttribute("class"));

            if (o.hasAttribute("gid")) {
                long raw = Long.parseLong(o.getAttribute("gid"));
                out.put(p + "gid", String.valueOf(raw & GID_MASK));
                if (flipOf(raw) != 0) out.put(p + "flip", String.valueOf(flipOf(raw)));
            }

            NodeList props = o.getElementsByTagName("property");
            for (int j = 0; j < props.getLength(); j++) {
                Element pr = (Element) props.item(j);
                out.put(p + pr.getAttribute("name"), propertyValue(pr));
            }
        }

        // store() escapes special characters so Properties.load() reads them back correctly
        Properties result = new Properties() {
            @Override
            public Set<Map.Entry<Object, Object>> entrySet() {
                Set<Map.Entry<Object, Object>> ordered = new LinkedHashSet<>();
                out.forEach((k, v) -> ordered.add(new AbstractMap.SimpleEntry<>(k, v)));
                return ordered;
            }
        };
        result.putAll(out);
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(outPath), "UTF-8")) {
            result.store(writer, null);
        }
    }

    static int flipOf(long raw) {
        return ((raw & FLIP_H) != 0 ? 1 : 0)
            | ((raw & FLIP_V) != 0 ? 2 : 0)
            | ((raw & FLIP_D) != 0 ? 4 : 0);
    }

    static String propertyValue(Element pr) {
        return pr.hasAttribute("value") ? pr.getAttribute("value") : pr.getTextContent();
    }
}
