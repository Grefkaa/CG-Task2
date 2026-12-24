package cg.raster;

import java.util.Objects;

/** Находит две границы каждой строки и закрашивает пиксели между ними. */
public final class ScanlineTriangleRasterizer implements TriangleRasterizer {
    @Override
    public void render(PixelSurface target, Vertex a, Vertex b, Vertex c) {
        Objects.requireNonNull(target, "target");
        Triangle triangle = new Triangle(a, b, c);
        if (triangle.orientation == 0 || target.width() == 0) {
            return;
        }
        if (triangle.maxX < 0 || triangle.minX >= target.width()) {
            return;
        }

        Vertex top = triangle.top;
        Vertex middle = triangle.middle;
        Vertex bottom = triangle.bottom;
        Edge longEdge = new Edge(top, bottom);
        Edge upperEdge = new Edge(top, middle);
        Edge lowerEdge = new Edge(middle, bottom);
        int firstY = Math.max(0, top.y());
        int lastY = Math.min(target.height() - 1, bottom.y());
        for (int y = firstY; y <= lastY; y++) {
            Edge shortEdge = lowerEdge;
            // При плоском основании верхнее ребро доходит до самой последней строки.
            if (y < middle.y() || middle.y() == bottom.y()) {
                shortEdge = upperEdge;
            }

            Edge leftEdge = longEdge;
            Edge rightEdge = shortEdge;
            if (triangle.orientation < 0) {
                leftEdge = shortEdge;
                rightEdge = longEdge;
            }
            int firstX = Math.max(0, leftEdge.firstPixelAt(y));
            int lastX = Math.min(target.width() - 1, rightEdge.lastPixelAt(y));
            for (int x = firstX; x <= lastX; x++) {
                target.setArgb(x, y, triangle.colorAt(x, y));
            }
        }
    }

    private record Edge(Vertex top, Vertex bottom) {
        // Если границы строки 2,3 и 7,8, внутри находятся центры от 3 до 7 включительно.
        int firstPixelAt(int y) {
            return (int) Math.ceilDiv(xNumeratorAt(y), height());
        }

        int lastPixelAt(int y) {
            return (int) Math.floorDiv(xNumeratorAt(y), height());
        }

        private long height() {
            return (long) bottom.y() - top.y();
        }

        // Координата пересечения строки y с ребром равна xNumeratorAt(y) / height().
        private long xNumeratorAt(int y) {
            long rowsToBottom = (long) bottom.y() - y;
            long rowsFromTop = (long) y - top.y();
            return rowsToBottom * top.x() + rowsFromTop * bottom.x();
        }
    }
}
