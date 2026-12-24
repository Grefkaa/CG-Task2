package cg.raster;

import java.math.BigInteger;

/** Формат 0xAARRGGBB. Каждый из четырёх каналов занимает восемь бит. */
final class Argb {
    private Argb() {}

    static int interpolate(int start, int end, long step, long steps) {
        int result = 0;
        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
            long sum = channel(start, shift) * (steps - step) + channel(end, shift) * step;
            result |= (int) ((sum + steps / 2) / steps) << shift;
        }
        return result;
    }

    static int barycentric(int a, int b, int c, long wa, long wb, long wc) {
        long area = wa + wb + wc;
        int result = 0;
        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
            long sum = channel(a, shift) * wa + channel(b, shift) * wb + channel(c, shift) * wc;
            result |= (int) ((sum + area / 2) / area) << shift;
        }
        return result;
    }

    // Такой же расчёт для треугольников, у которых площадь может превысить Long.MAX_VALUE.
    static int barycentric(int a, int b, int c, BigInteger wa, BigInteger wb, BigInteger wc) {
        BigInteger area = wa.add(wb).add(wc);
        BigInteger halfArea = area.divide(BigInteger.TWO);
        int result = 0;
        for (int shift = 0; shift < Integer.SIZE; shift += Byte.SIZE) {
            BigInteger first = wa.multiply(BigInteger.valueOf(channel(a, shift)));
            BigInteger second = wb.multiply(BigInteger.valueOf(channel(b, shift)));
            BigInteger third = wc.multiply(BigInteger.valueOf(channel(c, shift)));
            BigInteger sum = first.add(second).add(third);
            result |= sum.add(halfArea).divide(area).intValueExact() << shift;
        }
        return result;
    }

    private static int channel(int argb, int shift) {
        return (argb >>> shift) & 0xFF;
    }
}
