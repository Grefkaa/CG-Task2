import cg.raster.LineRasterizer;
import cg.raster.PixelSurface;
import cg.raster.TriangleRasterizer;
import cg.raster.Vertex;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Совместимость с исходным API учебного проекта. Для нового кода используйте cg.raster. */
public final class Rasterization {
    private Rasterization() {}

    public static void fillTriangle(BufferedImage image, int x0, int y0, Color color0,
                                    int x1, int y1, Color color1, int x2, int y2, Color color2) {
        TriangleRasterizer.fill(PixelSurface.of(image),
                new Vertex(x0, y0, color0), new Vertex(x1, y1, color1), new Vertex(x2, y2, color2));
    }

    public static void drawLine(BufferedImage image, int x0, int y0, Color startColor,
                                int x1, int y1, Color endColor) {
        LineRasterizer.draw(PixelSurface.of(image),
                new Vertex(x0, y0, startColor), new Vertex(x1, y1, endColor));
    }
}
