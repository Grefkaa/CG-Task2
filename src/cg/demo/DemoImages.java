package cg.demo;

import cg.raster.LineRasterizer;
import cg.raster.PixelSurface;
import cg.raster.ScanlineTriangleRasterizer;
import cg.raster.TriangleRasterizer;
import cg.raster.Vertex;
import java.awt.Color;
import java.awt.image.BufferedImage;

public final class DemoImages {
    private DemoImages() {
    }

    public static BufferedImage triangles() {
        return triangles(new ScanlineTriangleRasterizer());
    }

    public static BufferedImage triangles(TriangleRasterizer rasterizer) {
        BufferedImage image = new BufferedImage(384, 288, BufferedImage.TYPE_INT_RGB);
        PixelSurface surface = PixelSurface.of(image);

        rasterizer.render(surface, new Vertex(127, 30, Color.RED),
                new Vertex(18, 246, Color.GREEN), new Vertex(242, 246, Color.BLUE));

        Color gold = new Color(255, 204, 82);
        Color coral = new Color(247, 87, 98);
        Color cyan = new Color(62, 225, 222);
        Vertex topLeft = new Vertex(258, 52, gold);
        Vertex bottomRight = new Vertex(360, 141, new Color(135, 89, 235));
        rasterizer.render(surface, topLeft, new Vertex(360, 52, coral), bottomRight);
        rasterizer.render(surface, topLeft, new Vertex(258, 141, cyan), bottomRight);

        rasterizer.render(surface, new Vertex(255, 244, cyan),
                new Vertex(354, 175, coral), new Vertex(333, 230, gold));
        return image;
    }

    public static BufferedImage lines() {
        BufferedImage image = new BufferedImage(256, 192, BufferedImage.TYPE_INT_RGB);
        PixelSurface surface = PixelSurface.of(image);
        int[][] coordinates = {
                {108, 23}, {148, 23}, {182, 42}, {201, 76}, {201, 116}, {182, 150},
                {148, 169}, {108, 169}, {74, 150}, {55, 116}, {55, 76}, {74, 42}
        };
        Vertex[] vertices = new Vertex[coordinates.length];
        for (int i = 0; i < vertices.length; i++) {
            Color color = Color.getHSBColor((float) i / vertices.length, 0.85f, 1f);
            vertices[i] = new Vertex(coordinates[i][0], coordinates[i][1], color);
        }
        for (int i = 0; i < vertices.length; i++) {
            LineRasterizer.draw(surface, vertices[i], vertices[(i + 1) % vertices.length]);
        }

        Vertex center = new Vertex(128, 96, Color.WHITE);
        LineRasterizer.draw(surface, center, center);
        return image;
    }
}
