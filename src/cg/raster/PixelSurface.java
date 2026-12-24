package cg.raster;

import java.awt.image.BufferedImage;
import java.util.Objects;

/** Холст с началом в левом верхнем углу. Размеры задаются в пикселях. */
public interface PixelSurface {
    int width();

    int height();

    /** Записывает цвет 0xAARRGGBB. За отсечение по границам отвечает растеризатор. */
    void setArgb(int x, int y, int argb);

    static PixelSurface of(BufferedImage image) {
        return new ImageSurface(Objects.requireNonNull(image, "image"));
    }
}
