import cg.demo.DemoImages;
import java.awt.Image;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class Main {
    static JTabbedPane createTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Треугольники", pixelView(DemoImages.triangles(), 2));
        tabs.addTab("Отрезки", pixelView(DemoImages.lines(), 3));
        return tabs;
    }

    private static JLabel pixelView(BufferedImage image, int scale) {
        Image enlarged = image.getScaledInstance(image.getWidth() * scale,
                image.getHeight() * scale, Image.SCALE_REPLICATE);
        return new JLabel(new ImageIcon(enlarged));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Растеризация и интерполяция цвета");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(createTabs());
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
