package cg.raster;

/**
 * Заливка треугольника по целочисленным центрам пикселей, включая рёбра.
 * Цвет интерполируется по трём вершинам. Треугольник нулевой площади пропускается.
 */
@FunctionalInterface
public interface TriangleRasterizer {
    void render(PixelSurface target, Vertex a, Vertex b, Vertex c);

    /** Сохраняет прежний вызов построчного алгоритма. */
    static void fill(PixelSurface target, Vertex a, Vertex b, Vertex c) {
        new ScanlineTriangleRasterizer().render(target, a, b, c);
    }
}
