import cg.raster.BoundingBoxTriangleRasterizer;
import cg.raster.LineRasterizer;
import cg.raster.PixelSurface;
import cg.raster.ScanlineTriangleRasterizer;
import cg.raster.TriangleRasterizer;
import cg.raster.Vertex;
import java.util.Random;

public class RasterizationTest {
    private static final int RED = 0xFFFF0000;
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;
    private static final int WHITE = 0xFFFFFFFF;

    private final TriangleRasterizer rasterizer;

    private RasterizationTest(TriangleRasterizer rasterizer) {
        this.rasterizer = rasterizer;
    }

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
        TriangleRasterizer scanline = new ScanlineTriangleRasterizer();
        TriangleRasterizer boundingBox = new BoundingBoxTriangleRasterizer();
        new RasterizationTest(scanline).testContract();
        new RasterizationTest(boundingBox).testContract();
        compareRasters(scanline, boundingBox);
        testLineOnArraySurface();
        System.out.println("Triangle and array surface tests passed.");
    }

    private static void testLineOnArraySurface() {
        TestSurface surface = new TestSurface(2, 1);
        LineRasterizer.draw(surface, new Vertex(-1, 0, RED), new Vertex(1, 0, BLUE));
        expectPixel(surface, 0, 0, 0xFF800080);
        expectPixel(surface, 1, 0, BLUE);
    }

    private void testContract() {
        testGradient();
        testCoverage();
        testAdjacentTriangles();
        testClipping();
        testExtremeCoordinates();
        testEmptySurfaceAndNullArguments();
    }

    private void testGradient() {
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

    private void testCoverage() {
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

    private void testClipping() {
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

    private void testAdjacentTriangles() {
        // Соседние треугольники делят диагональ. Внутри квадрата нет разрывов.
        TestSurface image = new TestSurface(6, 6);
        rasterizer.render(image, new Vertex(1, 1, RED), new Vertex(4, 1, RED), new Vertex(4, 4, RED));
        rasterizer.render(image, new Vertex(1, 1, BLUE), new Vertex(1, 4, BLUE), new Vertex(4, 4, BLUE));
        for (int y = 1; y <= 4; y++) {
            for (int x = 1; x <= 4; x++) {
                int expectedColor = BLUE;
                if (x > y) {
                    expectedColor = RED;
                }
                expectPixel(image, x, y, expectedColor);
            }
        }
    }

    private void testExtremeCoordinates() {
        // Середина длинного ребра. Значение синего 46,5 должно округлиться до 47.
        int size = 10_000_001;
        TestSurface midpoint = new TestSurface(1, 1);
        rasterizer.render(midpoint, new Vertex(-size, 0, 0xFF00002E),
                new Vertex(size, 0, 0xFF00002F), white(0, size));
        expectPixel(midpoint, 0, 0, 0xFF00002F);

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

    private void testEmptySurfaceAndNullArguments() {
        Vertex a = white(0, 0), b = white(1, 0), c = white(0, 1);
        rasterizer.render(new TestSurface(0, 4), a, b, c);
        rasterizer.render(new TestSurface(4, 0), a, b, c);
        TestSurface target = new TestSurface(2, 2);
        expectNullPointer(() -> rasterizer.render(null, a, b, c));
        expectNullPointer(() -> rasterizer.render(target, null, b, c));
        expectNullPointer(() -> rasterizer.render(target, a, null, c));
        expectNullPointer(() -> rasterizer.render(target, a, b, null));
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

    private void checkMask(Vertex a, Vertex b, Vertex c, String... rows) {
        Vertex[] triangle = {a, b, c};
        for (int[] order : ORDERS) {
            TestSurface image = render(rows[0].length(), rows.length, triangle, order);
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    int expectedColor = 0;
                    if (rows[y].charAt(x) == '#') {
                        expectedColor = WHITE;
                    }
                    expectPixel(image, x, y, expectedColor);
                }
            }
        }
    }

    private TestSurface render(int width, int height, Vertex[] vertices, int[] order) {
        TestSurface image = new TestSurface(width, height);
        rasterizer.render(image, vertices[order[0]], vertices[order[1]], vertices[order[2]]);
        return image;
    }

    private static void expectPixel(TestSurface image, int x, int y, int expected) {
        int actual = image.pixels[y][x];
        if (actual != expected) {
            throw new AssertionError(String.format("Pixel (%d, %d): expected %08X, got %08X",
                    x, y, expected, actual));
        }
    }

    private static void compareRasters(TriangleRasterizer first, TriangleRasterizer second) {
        Random random = new Random(8032);
        for (int i = 0; i < 500; i++) {
            Vertex[] vertices = new Vertex[3];
            for (int j = 0; j < vertices.length; j++) {
                int x = random.nextInt(-8, 24);
                int y = random.nextInt(-8, 24);
                if (i >= 400) {
                    x = random.nextInt();
                    y = random.nextInt();
                }
                vertices[j] = new Vertex(x, y, random.nextInt());
            }
            TestSurface expected = new TestSurface(16, 16);
            TestSurface actual = new TestSurface(16, 16);
            first.render(expected, vertices[0], vertices[1], vertices[2]);
            second.render(actual, vertices[0], vertices[1], vertices[2]);
            for (int y = 0; y < actual.height(); y++) {
                for (int x = 0; x < actual.width(); x++) {
                    expectPixel(actual, x, y, expected.pixels[y][x]);
                }
            }
        }
    }
}
