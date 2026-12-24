package cg.raster;

import java.util.Objects;

/** Проверяет центры пикселей внутри ограничивающего прямоугольника. */
public final class BoundingBoxTriangleRasterizer implements TriangleRasterizer {
    @Override
    public void render(PixelSurface target, Vertex a, Vertex b, Vertex c) {
        Objects.requireNonNull(target, "target");
        Triangle triangle = new Triangle(a, b, c);
        if (triangle.orientation == 0) {
            return;
        }
        int left = Math.max(0, triangle.minX);
        int right = Math.min(target.width() - 1, triangle.maxX);
        int top = Math.max(0, triangle.top.y());
        int bottom = Math.min(target.height() - 1, triangle.bottom.y());
        if (left > right) {
            return;
        }
        for (int y = top; y <= bottom; y++) {
            for (int x = left; x <= right; x++) {
                if (triangle.contains(x, y)) {
                    target.setArgb(x, y, triangle.colorAt(x, y));
                }
            }
        }
    }
}
