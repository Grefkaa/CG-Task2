import cg.raster.PixelSurface;
import cg.raster.TriangleRasterizer;
import cg.raster.Vertex;

public class RasterizationTest {
    private static final int RED = 0xFFFF0000;
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;
    private static final int WHITE = 0xFFFFFFFF;

    // Собственная поверхность обнаруживает любую попытку записи за границей строки или столбца.
    private static final class TestSurface implements PixelSurface {
        private final int width;
        private final int[][] pixels;

        TestSurface(int width, int height) {
            this.width = width;
            pixels = new int[height][width];
        }

        @Override public int width() { return width; }
        @Override public int height() { return pixels.length; }
        @Override public void setArgb(int x, int y, int argb) { pixels[y][x] = argb; }
    }

    private static final int[][] ORDERS = {
            {0, 1, 2}, {1, 2, 0}, {2, 0, 1},
            {0, 2, 1}, {2, 1, 0}, {1, 0, 2}
    };

    public static void main(String[] args) {
        testGradient();
        testCoverage();
        testAdjacentTriangles();
        testClipping();
        testExtremeCoordinates();
        testEmptySurfaceAndNullArguments();
        System.out.println("Triangle rasterization tests passed.");
    }

    private static void testGradient() {
        int red = 0x20FF0000;
        int green = 0x8000FF00;
        int blue = 0xE00000FF;
        Vertex[] triangle = {new Vertex(1, 1, red), new Vertex(7, 1, green), new Vertex(1, 7, blue)};
        for (int[] order : ORDERS) {
            TestSurface image = render(9, 9, triangle, order);
            expectPixel(image, 1, 1, red);
            expectPixel(image, 7, 1, green);
            expectPixel(image, 1, 7, blue);
            // В центре тяжести веса равны 1/3, в середине ребра — 1/2, 1/2 и 0.
            expectPixel(image, 3, 3, 0x80555555);
            expectPixel(image, 4, 1, 0x50808000);
            // Значение 42.5 в двух каналах должно округлиться до 43.
            expectPixel(image, 2, 2, 0x50AA2B2B);
            for (int y = 0; y < image.height(); y++) {
                for (int x = 0; x < image.width(); x++) {
                    if (x < 1 || y < 1 || x + y > 8) {
                        expectPixel(image, x, y, 0);
                    }
                }
            }
        }
    }

    private static void testCoverage() {
        checkMask(white(1, 1), white(5, 1), white(3, 5),
                ".......", ".#####.", "..###..", "..###..", "...#...", "...#...");
        checkMask(white(1, 1), white(5, 2), white(2, 3),
                ".......", ".#.....", "..####.", "..#....", ".......");
        checkMask(white(1, 1), white(2, 4), white(3, 6),
                ".....", ".#...", ".....", ".....", "..#..", ".....", "...#.");
        checkMask(white(1, 1), white(2, 2), white(3, 3), "....", "....", "....", "....");
        checkMask(white(1, 1), white(1, 1), white(2, 3), "....", "....", "....", "....");
        checkMask(white(1, 1), white(1, 1), white(1, 1), "....", "....");
    }

    private static void testClipping() {
        checkMask(white(-3, -3), white(7, -3), white(-3, 7),
                "#####", "####.", "###..", "##...", "#....");
        checkMask(white(-5, 1), white(-3, 3), white(-1, 0), "....", "....");

        // После переноса в большой буфер цвет тех же пикселей должен сохраниться.
        Vertex[] clipped = {new Vertex(-3, 0, RED), new Vertex(4, -2, GREEN),
                new Vertex(2, 6, BLUE)};
        Vertex[] shifted = new Vertex[3];
        for (int i = 0; i < clipped.length; i++) {
            Vertex v = clipped[i];
            shifted[i] = new Vertex(v.x() + 3, v.y() + 2, v.argb());
        }
        TestSurface reference = render(9, 10, shifted, ORDERS[0]);
        for (int[] order : ORDERS) {
            TestSurface actual = render(5, 5, clipped, order);
            for (int y = 0; y < actual.height(); y++) {
                for (int x = 0; x < actual.width(); x++) {
                    expectPixel(actual, x, y, reference.pixels[y + 2][x + 3]);
                }
            }
        }
    }

    private static void testAdjacentTriangles() {
        // Соседние треугольники делят диагональ. Внутри квадрата нет разрывов.
        TestSurface image = new TestSurface(6, 6);
        TriangleRasterizer.fill(image, new Vertex(1, 1, RED), new Vertex(4, 1, RED), new Vertex(4, 4, RED));
        TriangleRasterizer.fill(image, new Vertex(1, 1, BLUE), new Vertex(1, 4, BLUE), new Vertex(4, 4, BLUE));
        for (int y = 1; y <= 4; y++) {
            for (int x = 1; x <= 4; x++) {
                expectPixel(image, x, y, x > y ? RED : BLUE);
            }
        }
    }

    private static void testExtremeCoordinates() {
        // Диагональ x = y пересекает холст. Удвоенная площадь больше Long.MAX_VALUE.
        int min = Integer.MIN_VALUE;
        int max = Integer.MAX_VALUE;
        checkMask(white(min, min), white(max, max), white(min, max),
                "#...", "##..", "###.", "####");
        // Для почти совпадающих направлений удвоенная площадь равна единице.
        checkMask(white(0, 0), white(max, max - 1), white(max - 1, max - 2),
                "#...", "....", "....", "....");
    }

    private static Vertex white(int x, int y) {
        return new Vertex(x, y, WHITE);
    }

    private static void testEmptySurfaceAndNullArguments() {
        Vertex a = white(0, 0), b = white(1, 0), c = white(0, 1);
        TriangleRasterizer.fill(new TestSurface(0, 4), a, b, c);
        TriangleRasterizer.fill(new TestSurface(4, 0), a, b, c);
        TestSurface target = new TestSurface(2, 2);
        expectNullPointer(() -> TriangleRasterizer.fill(null, a, b, c));
        expectNullPointer(() -> TriangleRasterizer.fill(target, null, b, c));
        expectNullPointer(() -> TriangleRasterizer.fill(target, a, null, c));
        expectNullPointer(() -> TriangleRasterizer.fill(target, a, b, null));
        expectNullPointer(() -> PixelSurface.of(null));
        expectNullPointer(() -> new Vertex(0, 0, null));
    }

    private static void expectNullPointer(Runnable action) {
        try {
            action.run();
        } catch (NullPointerException expected) {
            return;
        }
        throw new AssertionError("Expected NullPointerException");
    }

    private static void checkMask(Vertex a, Vertex b, Vertex c, String... rows) {
        Vertex[] triangle = {a, b, c};
        for (int[] order : ORDERS) {
            TestSurface image = render(rows[0].length(), rows.length, triangle, order);
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    expectPixel(image, x, y, rows[y].charAt(x) == '#' ? WHITE : 0);
                }
            }
        }
    }

    private static TestSurface render(int width, int height, Vertex[] vertices, int[] order) {
        TestSurface image = new TestSurface(width, height);
        TriangleRasterizer.fill(image, vertices[order[0]], vertices[order[1]], vertices[order[2]]);
        return image;
    }

    private static void expectPixel(TestSurface image, int x, int y, int expected) {
        int actual = image.pixels[y][x];
        if (actual != expected) {
            throw new AssertionError(String.format("Pixel (%d, %d): expected %08X, got %08X",
                    x, y, expected, actual));
        }
    }
}
