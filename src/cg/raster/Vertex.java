package cg.raster;

import java.awt.Color;
import java.util.Objects;

/** Координаты центра пикселя и цвет 0xAARRGGBB. */
public record Vertex(int x, int y, int argb) {
    public Vertex(int x, int y, Color color) {
        this(x, y, Objects.requireNonNull(color, "color").getRGB());
    }
}
