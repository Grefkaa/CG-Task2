import java.awt.Color;
import java.awt.image.BufferedImage;

public class RasterizationTest {
    private record Vertex(int x, int y, Color color) {}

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
        System.out.println("Triangle rasterization tests passed.");
    }

    private static void testGradient() {
        Color red = new Color(255, 0, 0, 32);
        Color green = new Color(0, 255, 0, 128);
        Color blue = new Color(0, 0, 255, 224);
        Vertex[] triangle = {new Vertex(1, 1, red), new Vertex(7, 1, green), new Vertex(1, 7, blue)};
        for (int[] order : ORDERS) {
            BufferedImage image = render(9, 9, triangle, order);
            expectPixel(image, 1, 1, red.getRGB());
            expectPixel(image, 7, 1, green.getRGB());
            expectPixel(image, 1, 7, blue.getRGB());
            // В центре тяжести веса равны 1/3, в середине ребра — 1/2, 1/2 и 0.
            expectPixel(image, 3, 3, new Color(85, 85, 85, 128).getRGB());
            expectPixel(image, 4, 1, new Color(128, 128, 0, 80).getRGB());
            // Значение 42.5 в двух каналах должно округлиться до 43.
            expectPixel(image, 2, 2, new Color(170, 43, 43, 80).getRGB());
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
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
        Vertex[] clipped = {new Vertex(-3, 0, Color.RED), new Vertex(4, -2, Color.GREEN),
                new Vertex(2, 6, Color.BLUE)};
        Vertex[] shifted = new Vertex[3];
        for (int i = 0; i < clipped.length; i++) {
            Vertex v = clipped[i];
            shifted[i] = new Vertex(v.x + 3, v.y + 2, v.color);
        }
        BufferedImage reference = render(9, 10, shifted, ORDERS[0]);
        for (int[] order : ORDERS) {
            BufferedImage actual = render(5, 5, clipped, order);
            for (int y = 0; y < actual.getHeight(); y++) {
                for (int x = 0; x < actual.getWidth(); x++) {
                    expectPixel(actual, x, y, reference.getRGB(x + 3, y + 2));
                }
            }
        }
    }

    private static void testAdjacentTriangles() {
        // Соседние треугольники делят диагональ. Внутри квадрата нет разрывов.
        BufferedImage image = new BufferedImage(6, 6, BufferedImage.TYPE_INT_ARGB);
        Rasterization.fillTriangle(image, 1, 1, Color.RED, 4, 1, Color.RED, 4, 4, Color.RED);
        Rasterization.fillTriangle(image, 1, 1, Color.BLUE, 1, 4, Color.BLUE, 4, 4, Color.BLUE);
        for (int y = 1; y <= 4; y++) {
            for (int x = 1; x <= 4; x++) {
                expectPixel(image, x, y, (x > y ? Color.RED : Color.BLUE).getRGB());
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
        return new Vertex(x, y, Color.WHITE);
    }

    private static void checkMask(Vertex a, Vertex b, Vertex c, String... rows) {
        Vertex[] triangle = {a, b, c};
        for (int[] order : ORDERS) {
            BufferedImage image = render(rows[0].length(), rows.length, triangle, order);
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    expectPixel(image, x, y, rows[y].charAt(x) == '#' ? Color.WHITE.getRGB() : 0);
                }
            }
        }
    }

    private static BufferedImage render(int width, int height, Vertex[] vertices, int[] order) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Vertex a = vertices[order[0]], b = vertices[order[1]], c = vertices[order[2]];
        Rasterization.fillTriangle(image, a.x, a.y, a.color, b.x, b.y, b.color, c.x, c.y, c.color);
        return image;
    }

    private static void expectPixel(BufferedImage image, int x, int y, int expected) {
        int actual = image.getRGB(x, y);
        if (actual != expected) {
            throw new AssertionError(String.format("Pixel (%d, %d): expected %08X, got %08X",
                    x, y, expected, actual));
        }
    }
}
