/*
 * Fundamentals Dojo - learn bits, fixed-point numbers, struct layout and C traps, hands on.
 * Copyright 2026 Saliya Ruchiranga. Sponsored by digimetz (https://digimetz.com).
 * Licensed under the Apache License, Version 2.0; see the LICENSE and NOTICE files.
 */
package dojo.theme;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads the toolbar/menu PNG icons from /resources/icons/NAME.png (inside
 * the jar). A missing icon never breaks the UI -- it just comes back as a
 * blank placeholder of the right size.
 */
public final class Icons {

    public static final int SIZE = 20;

    private static final Map<String, ImageIcon> CACHE = new HashMap<>();
    private static final Map<String, ImageIcon> DISABLED = new HashMap<>();

    private Icons() {
    }

    public static synchronized ImageIcon get(String name) {
        ImageIcon icon = CACHE.get(name);
        if (icon == null) {
            icon = new ImageIcon(load(name));
            CACHE.put(name, icon);
        }
        return icon;
    }

    /** Same icon at ~35% opacity, so disabled toolbar buttons fade out instead of turning flat gray. */
    public static synchronized ImageIcon disabled(String name) {
        ImageIcon icon = DISABLED.get(name);
        if (icon == null) {
            BufferedImage src = load(name);
            BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            g.drawImage(src, 0, 0, null);
            g.dispose();
            icon = new ImageIcon(out);
            DISABLED.put(name, icon);
        }
        return icon;
    }

    private static BufferedImage load(String name) {
        try (InputStream in = Icons.class.getResourceAsStream("/dojo/resources/icons/" + name + ".png")) {
            if (in != null) {
                BufferedImage img = ImageIO.read(in);
                if (img != null) return img;
            }
        } catch (Exception ignored) {
        }
        return new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    }
}
