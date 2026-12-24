package cg.raster;

import java.awt.image.BufferedImage;

record ImageSurface(BufferedImage image) implements PixelSurface {
    @Override
    public int width() {
        return image.getWidth();
    }

    @Override
    public int height() {
        return image.getHeight();
    }

    @Override
    public void setArgb(int x, int y, int argb) {
        image.setRGB(x, y, argb);
    }
}
