package cg.raster;

import java.util.Objects;

/** Растеризация отрезка алгоритмом Брезенхэма с линейным переходом цвета. */
public final class LineRasterizer {
    private LineRasterizer() {
    }

    /**
     * Закрашивает оба конца и интерполирует каналы ARGB по всей длине отрезка.
     * При отсечении видимая часть сохраняет исходный градиент. Если концы
     * совпадают, пиксель получает цвет первой вершины.
     * @throws NullPointerException если поверхность или вершина равна null
     */
    public static void draw(PixelSurface target, Vertex start, Vertex end) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");

        // Канонический порядок сохраняет выбор пикселя на границе округления при развороте.
        if (start.x() > end.x() || (start.x() == end.x() && start.y() > end.y())) {
            Vertex temporary = start;
            start = end;
            end = temporary;
        }

        int width = target.width();
        int height = target.height();
        if (width <= 0 || height <= 0) {
            return;
        }
        long dx = (long) end.x() - start.x();
        long dy = Math.abs((long) end.y() - start.y());
        int yDirection = Integer.compare(end.y(), start.y());
        boolean xMajor = dx >= dy;
        long steps = Math.max(dx, dy);
        if (steps == 0) {
            if (start.x() >= 0 && start.x() < width && start.y() >= 0 && start.y() < height) {
                target.setArgb(start.x(), start.y(), start.argb());
            }
            return;
        }

        // На ведущей оси один шаг равен одному пикселю. Отсекаем невидимые шаги.
        long origin = start.x();
        int direction = 1;
        int extent = width;
        if (!xMajor) {
            origin = start.y();
            direction = yDirection;
            extent = height;
        }
        long atZero = -origin * direction;
        long atLastPixel = (extent - 1L - origin) * direction;
        long first = Math.max(0, Math.min(atZero, atLastPixel));
        long last = Math.min(steps, Math.max(atZero, atLastPixel));
        if (first > last) {
            return;
        }

        // При длинах осей M и m Брезенхэм делает floor((k*m + floor(M/2))/M)
        // шагов по малой оси к шагу k. Остаток даёт ошибку для следующего шага.
        // Для первого видимого шага k <= 2^31, а m,M <= 2^32-1, поэтому сумма помещается в long.
        long minorLength = Math.min(dx, dy);
        long numerator = first * minorLength + steps / 2;
        long minorSteps = numerator / steps;
        long error = numerator % steps;
        long xSteps = first;
        long ySteps = minorSteps;
        if (!xMajor) {
            xSteps = minorSteps;
            ySteps = first;
        }
        int x = (int) (start.x() + xSteps);
        int y = (int) (start.y() + yDirection * ySteps);
        for (long step = first; step <= last; step++) {
            if (x >= 0 && x < width && y >= 0 && y < height) {
                target.setArgb(x, y, Argb.interpolate(start.argb(), end.argb(), step, steps));
            }
            error += minorLength;
            boolean moveMinor = error >= steps;
            if (moveMinor) {
                error -= steps;
            }
            if (xMajor || moveMinor) {
                x++;
            }
            if (!xMajor || moveMinor) {
                y += yDirection;
            }
        }
    }
}
