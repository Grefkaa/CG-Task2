import java.awt.Color;
import java.awt.Image;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

public class Main {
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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BufferedImage image = createDemoImage();
            int scale = 3;
            Image enlarged = image.getScaledInstance(image.getWidth() * scale,
                    image.getHeight() * scale, Image.SCALE_REPLICATE);
            JFrame frame = new JFrame("Растеризация отрезков с градиентом");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new JLabel(new ImageIcon(enlarged)));
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
