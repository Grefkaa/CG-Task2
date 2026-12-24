package cg.raster;

import java.awt.image.BufferedImage;

public class LineRasterizerTest {
    private static final int WIDTH = 11;
    private static final int HEIGHT = 9;
    private static final int START_COLOR = 0x31AF28EF;
    private static final int END_COLOR = 0xC094D416;

    public static void main(String[] args) {
        testAllDirections();
        testExtremeCoordinates();
        testNullArguments();
        System.out.println("Line rasterization tests passed.");
    }

    private static void testAllDirections() {
        int[][] origins = {{5, 4}, {-3, 5}, {12, 4}, {6, -2}, {7, 11}};
        for (int[] origin : origins) {
            Vertex start = new Vertex(origin[0], origin[1], START_COLOR);
            for (int dy = -9; dy <= 9; dy++) {
                for (int dx = -10; dx <= 10; dx++) {
                    Vertex end = new Vertex(start.x() + dx, start.y() + dy, END_COLOR);
                    checkBothDirections(start, end, referenceImage(start, end));
                }
            }
        }
    }

    // Эталон проходит весь небольшой отрезок классическим Брезенхэмом с общей ошибкой для x и y.
    private static BufferedImage referenceImage(Vertex start, Vertex end) {
        if (start.x() > end.x() || (start.x() == end.x() && start.y() > end.y())) {
            return referenceImage(end, start);
        }
        BufferedImage image = blankImage();
        int dx = end.x() - start.x();
        int dy = Math.abs(end.y() - start.y());
        int error = dx - dy;
        int x = start.x();
        int y = start.y();
        int steps = Math.max(dx, dy);
        for (int step = 0; ; step++) {
            if (x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT) {
                image.setRGB(x, y, steps == 0 ? start.argb() : expectedColor(start, end, step, steps));
            }
            if (x == end.x() && y == end.y()) {
                return image;
            }
            int twiceError = 2 * error;
            if (twiceError >= -dy) {
                error -= dy;
                x++;
            }
            if (twiceError <= dx) {
                error += dx;
                y += Integer.compare(end.y(), start.y());
            }
        }
    }

    private static void testExtremeCoordinates() {
        int min = Integer.MIN_VALUE;
        int max = Integer.MAX_VALUE;
        Vertex start = new Vertex(min, min, START_COLOR);
        Vertex end = new Vertex(max, max, END_COLOR);
        BufferedImage diagonal = blankImage();
        for (int i = 0; i < Math.min(WIDTH, HEIGHT); i++) {
            diagonal.setRGB(i, i, expectedColor(start, end, (long) i - min, (long) max - min));
        }
        checkBothDirections(start, end, diagonal);

        start = new Vertex(min + 7, max, START_COLOR);
        end = new Vertex(max, min + 7, END_COLOR);
        BufferedImage descending = blankImage();
        for (int x = 0; x <= 6; x++) {
            descending.setRGB(x, 6 - x, expectedColor(start, end, (long) x - start.x(),
                    (long) end.x() - start.x()));
        }
        checkBothDirections(start, end, descending);

        start = new Vertex(-1_000_000_000, -2_000_000_000, START_COLOR);
        end = new Vertex(1_000_000_000, 2_000_000_000, END_COLOR);
        BufferedImage steep = blankImage();
        for (int y = 0; y < HEIGHT; y++) {
            steep.setRGB((y + 1) / 2, y, expectedColor(start, end, (long) y - start.y(),
                    (long) end.y() - start.y()));
        }
        checkBothDirections(start, end, steep);
        checkBothDirections(new Vertex(min, max, START_COLOR), new Vertex(max, max, END_COLOR), blankImage());
    }

    private static int expectedColor(Vertex start, Vertex end, long step, long steps) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = (start.argb() >>> shift) & 255;
            int b = (end.argb() >>> shift) & 255;
            int value = (int) Math.round((a * (steps - step) + b * step) / (double) steps);
            result |= value << shift;
        }
        return result;
    }

    private static void checkBothDirections(Vertex start, Vertex end, BufferedImage expected) {
        checkImage(start, end, expected);
        if (start.x() == end.x() && start.y() == end.y()) {
            // У вырожденного отрезка цвет зависит от того, какой конец передали первым.
            checkImage(end, start, referenceImage(end, start));
        } else {
            checkImage(end, start, expected);
        }
    }

    private static BufferedImage blankImage() {
        return new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
    }

    private static void checkImage(Vertex start, Vertex end, BufferedImage expected) {
        BufferedImage actual = blankImage();
        LineRasterizer.draw(PixelSurface.of(actual), start, end);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (actual.getRGB(x, y) != expected.getRGB(x, y)) {
                    throw new AssertionError(start + " to " + end + " differs at (" + x + ", " + y + ")");
                }
            }
        }
    }

    private static void testNullArguments() {
        Vertex v = new Vertex(-1, -1, 0);
        PixelSurface surface = PixelSurface.of(blankImage());
        expectNullFailure(() -> LineRasterizer.draw(null, v, v));
        expectNullFailure(() -> LineRasterizer.draw(surface, null, v));
        expectNullFailure(() -> LineRasterizer.draw(surface, v, null));
    }

    private static void expectNullFailure(Runnable draw) {
        try {
            draw.run();
        } catch (NullPointerException expected) {
            return;
        }
        throw new AssertionError("Expected NullPointerException");
    }
}
