package cg.raster;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

/** Вершины в порядке строк и общие для двух алгоритмов расчёты. */
final class Triangle {
    private static final Comparator<Vertex> BY_ROW =
            Comparator.comparingInt(Vertex::y).thenComparingInt(Vertex::x);

    final Vertex top;
    final Vertex middle;
    final Vertex bottom;
    final int minX;
    final int maxX;
    final int orientation;
    private final boolean useBigIntegers;

    Triangle(Vertex a, Vertex b, Vertex c) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(c, "c");
        Vertex[] vertices = {a, b, c};
        Arrays.sort(vertices, BY_ROW);
        top = vertices[0];
        middle = vertices[1];
        bottom = vertices[2];
        minX = Math.min(a.x(), Math.min(b.x(), c.x()));
        maxX = Math.max(a.x(), Math.max(b.x(), c.x()));

        // Определитель ограничен 2 * ширина * высота. Для цвета нужен
        // ещё множитель 255 и запас на округление. Делим до умножения.
        long width = (long) maxX - minX;
        long height = (long) bottom.y() - top.y();
        long safeBoxArea = Long.MAX_VALUE / 2 / 256;
        useBigIntegers = height > 0 && width > safeBoxArea / height;
        orientation = sideOf(top, middle, bottom.x(), bottom.y());
    }

    boolean contains(int x, int y) {
        // Внутренняя точка лежит с одной стороны от всех трёх направленных рёбер.
        return sideOf(top, middle, x, y) * orientation >= 0
                && sideOf(middle, bottom, x, y) * orientation >= 0
                && sideOf(bottom, top, x, y) * orientation >= 0;
    }

    private int sideOf(Vertex a, Vertex b, int x, int y) {
        if (useBigIntegers) {
            return exactDoubleArea(a, b, x, y).signum();
        }
        return Long.signum(signedDoubleArea(a, b, x, y));
    }

    /** Для внутренней точки веса равны площадям трёх частей, делённым на их сумму. */
    int colorAt(int x, int y) {
        if (!useBigIntegers) {
            long topWeight = Math.abs(signedDoubleArea(middle, bottom, x, y));
            long middleWeight = Math.abs(signedDoubleArea(bottom, top, x, y));
            long bottomWeight = Math.abs(signedDoubleArea(top, middle, x, y));
            return Argb.barycentric(top.argb(), middle.argb(), bottom.argb(),
                    topWeight, middleWeight, bottomWeight);
        }
        return Argb.barycentric(top.argb(), middle.argb(), bottom.argb(),
                exactDoubleArea(middle, bottom, x, y).abs(),
                exactDoubleArea(bottom, top, x, y).abs(),
                exactDoubleArea(top, middle, x, y).abs());
    }

    /** Определитель векторов AB и AP: знак задаёт сторону ребра, модуль — двойную площадь. */
    private static long signedDoubleArea(Vertex a, Vertex b, int x, int y) {
        long abX = (long) b.x() - a.x();
        long abY = (long) b.y() - a.y();
        long apX = (long) x - a.x();
        long apY = (long) y - a.y();

        return abX * apY - abY * apX;
    }

    private static BigInteger exactDoubleArea(Vertex a, Vertex b, int x, int y) {
        BigInteger abX = BigInteger.valueOf((long) b.x() - a.x());
        BigInteger abY = BigInteger.valueOf((long) b.y() - a.y());
        BigInteger apX = BigInteger.valueOf((long) x - a.x());
        BigInteger apY = BigInteger.valueOf((long) y - a.y());
        return abX.multiply(apY).subtract(abY.multiply(apX));
    }
}
