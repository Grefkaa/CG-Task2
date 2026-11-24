import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Comparator;

public final class Rasterization {
    private Rasterization() {
    }

    private record Vertex(int x, int y, Color color) {}

    /**
     * Заполняет треугольник горизонтальными строками, включая пиксели на рёбрах.
     * Целые координаты обозначают центры пикселей. Вершины можно передать в любом
     * порядке. Треугольник нулевой площади не закрашивает ни одного пикселя.
     */
    public static void fillTriangle(BufferedImage image, int x0, int y0, Color color0,
                                    int x1, int y1, Color color1, int x2, int y2, Color color2) {
        Vertex[] vertices = {
                new Vertex(x0, y0, color0), new Vertex(x1, y1, color1), new Vertex(x2, y2, color2)
        };
        Arrays.sort(vertices, Comparator.comparingInt(Vertex::y).thenComparingInt(Vertex::x));
        Vertex top = vertices[0], middle = vertices[1], bottom = vertices[2];
        double area = twiceArea(top, middle, bottom.x, bottom.y);
        if (area == 0) {
            return;
        }

        int firstY = Math.max(0, top.y);
        int lastY = Math.min(image.getHeight() - 1, bottom.y);
        boolean longEdgeOnLeft = area > 0;
        for (int y = firstY; y <= lastY; y++) {
            // Длинное ребро одно для обеих половин. Горизонтальное ребро
            // никогда не используется для деления, а средняя строка рисуется один раз.
            boolean upperHalf = y < middle.y || middle.y == bottom.y;
            Vertex from = upperHalf ? top : middle;
            Vertex to = upperHalf ? middle : bottom;
            int onLongEdge = scanlineLimit(top, bottom, y, longEdgeOnLeft);
            int onShortEdge = scanlineLimit(from, to, y, !longEdgeOnLeft);
            int left = Math.max(0, longEdgeOnLeft ? onLongEdge : onShortEdge);
            int right = Math.min(image.getWidth() - 1, longEdgeOnLeft ? onShortEdge : onLongEdge);
            if (left > right) {
                continue;
            }

            // Барицентрические веса равны удвоенным площадям трёх подтреугольников,
            // делённым на area. Вдоль строки их числители меняются с постоянным шагом.
            double weightTop = twiceArea(middle, bottom, left, y);
            double weightMiddle = twiceArea(bottom, top, left, y);
            double weightBottom = twiceArea(top, middle, left, y);
            for (int x = left; x <= right; x++) {
                int red = blend(top.color.getRed(), middle.color.getRed(), bottom.color.getRed(),
                        weightTop, weightMiddle, weightBottom, area);
                int green = blend(top.color.getGreen(), middle.color.getGreen(), bottom.color.getGreen(),
                        weightTop, weightMiddle, weightBottom, area);
                int blue = blend(top.color.getBlue(), middle.color.getBlue(), bottom.color.getBlue(),
                        weightTop, weightMiddle, weightBottom, area);
                int alpha = blend(top.color.getAlpha(), middle.color.getAlpha(), bottom.color.getAlpha(),
                        weightTop, weightMiddle, weightBottom, area);
                image.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
                weightTop += (long) middle.y - bottom.y;
                weightMiddle += (long) bottom.y - top.y;
                weightBottom += (long) top.y - middle.y;
            }
        }
    }

    private static int scanlineLimit(Vertex from, Vertex to, int y, boolean left) {
        long height = (long) to.y - from.y;
        // x(y) как дробь: слева нужно округлять вверх, справа — вниз.
        long numerator = ((long) to.y - y) * from.x + ((long) y - from.y) * to.x;
        return (int) (left ? Math.ceilDiv(numerator, height) : Math.floorDiv(numerator, height));
    }

    private static double twiceArea(Vertex a, Vertex b, int x, int y) {
        double dx = (long) b.x - a.x, dy = (long) b.y - a.y;
        double px = (long) x - a.x, py = (long) y - a.y;
        // Определитель dx * py - dy * px. Учитываем потерянные при умножении
        // младшие разряды для почти коллинеарных точек с большими координатами.
        double product = dy * px;
        return Math.fma(dx, py, -product) + Math.fma(-dy, px, product);
    }

    private static int blend(int a, int b, int c, double wa, double wb, double wc, double area) {
        return (int) Math.round((a * wa + b * wb + c * wc) / area);
    }

    /**
     * Рисует отрезок с линейным переходом цвета между концами.
     * Если концы совпадают, пиксель получает начальный цвет.
     */
    public static void drawLine(BufferedImage image, int x0, int y0, Color startColor,
                                int x1, int y1, Color endColor) {
        // Единый порядок обхода даёт тот же растр при перестановке концов.
        if (x0 > x1 || (x0 == x1 && y0 > y1)) {
            drawLine(image, x1, y1, endColor, x0, y0, startColor);
            return;
        }

        long dx = (long) x1 - x0;
        long dy = Math.abs((long) y1 - y0);
        int stepY = Integer.compare(y1, y0);
        long error = dx - dy;
        long steps = Math.max(dx, dy);

        int x = x0;
        int y = y0;
        for (long step = 0; ; step++) {
            if (x >= 0 && x < image.getWidth() && y >= 0 && y < image.getHeight()) {
                int argb = steps == 0 ? startColor.getRGB()
                        : interpolateColor(startColor, endColor, step, steps);
                image.setRGB(x, y, argb);
            }
            if (step == steps) {
                return;
            }

            // Оба решения о сдвиге принимаются по одной и той же ошибке.
            long twiceError = 2 * error;
            if (twiceError >= -dy) {
                error -= dy;
                x++;
            }
            if (twiceError <= dx) {
                error += dx;
                y += stepY;
            }
        }
    }

    private static int interpolateColor(Color start, Color end, long step, long steps) {
        return new Color(
                interpolate(start.getRed(), end.getRed(), step, steps),
                interpolate(start.getGreen(), end.getGreen(), step, steps),
                interpolate(start.getBlue(), end.getBlue(), step, steps),
                interpolate(start.getAlpha(), end.getAlpha(), step, steps)
        ).getRGB();
    }

    private static int interpolate(int start, int end, long step, long steps) {
        // Прибавляем половину знаменателя для округления к ближайшему целому.
        return (int) ((start * (steps - step) + end * step + steps / 2) / steps);
    }
}
