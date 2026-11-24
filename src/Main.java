import java.awt.Color;
import java.awt.Image;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class Main {
    static BufferedImage createTriangleDemoImage() {
        BufferedImage image = new BufferedImage(384, 288, BufferedImage.TYPE_INT_RGB);

        // Три основных цвета смешиваются поровну в центре тяжести.
        Rasterization.fillTriangle(image, 127, 30, Color.RED,
                18, 246, Color.GREEN, 242, 246, Color.BLUE);

        // Два треугольника с общим ребром: цвета его концов у обоих совпадают.
        Color gold = new Color(255, 204, 82);
        Color coral = new Color(247, 87, 98);
        Color violet = new Color(135, 89, 235);
        Color cyan = new Color(62, 225, 222);
        Rasterization.fillTriangle(image, 258, 52, gold,
                360, 52, coral, 360, 141, violet);
        Rasterization.fillTriangle(image, 258, 52, gold,
                258, 141, cyan, 360, 141, violet);

        // Узкий наклонный треугольник с вершинами на трёх разных строках.
        Rasterization.fillTriangle(image, 255, 244, cyan,
                354, 175, coral, 333, 230, gold);
        return image;
    }

    static BufferedImage createDemoImage() {
        BufferedImage image = new BufferedImage(256, 192, BufferedImage.TYPE_INT_RGB);

        // Обход контура включает все восемь октантов и отрезки вдоль обеих осей.
        int[][] vertices = {
                {108, 23}, {148, 23}, {182, 42}, {201, 76},
                {201, 116}, {182, 150}, {148, 169}, {108, 169},
                {74, 150}, {55, 116}, {55, 76}, {74, 42}
        };
        for (int i = 0; i < vertices.length; i++) {
            int next = (i + 1) % vertices.length;
            int[] start = vertices[i];
            int[] end = vertices[next];
            Color startColor = Color.getHSBColor((float) i / vertices.length, 0.85f, 1f);
            Color endColor = Color.getHSBColor((float) next / vertices.length, 0.85f, 1f);
            Rasterization.drawLine(image, start[0], start[1], startColor,
                    end[0], end[1], endColor);
        }

        Rasterization.drawLine(image, 128, 96, Color.WHITE, 128, 96, Color.WHITE);
        return image;
    }

    private static JLabel pixelView(BufferedImage image, int scale) {
        Image enlarged = image.getScaledInstance(image.getWidth() * scale,
                image.getHeight() * scale, Image.SCALE_REPLICATE);
        return new JLabel(new ImageIcon(enlarged));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Треугольники", pixelView(createTriangleDemoImage(), 2));
            tabs.addTab("Отрезки", pixelView(createDemoImage(), 3));

            JFrame frame = new JFrame("Растеризация и интерполяция цвета");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(tabs);
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
