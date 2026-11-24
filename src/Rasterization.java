import java.awt.Color;
import java.awt.image.BufferedImage;

public final class Rasterization {
    private Rasterization() {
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
