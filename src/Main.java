import cg.demo.DemoImages;
import cg.raster.BoundingBoxTriangleRasterizer;
import cg.raster.ScanlineTriangleRasterizer;
import cg.raster.TriangleRasterizer;
import java.awt.BorderLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class Main {
    static JTabbedPane createTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Треугольники", trianglePanel(new ScanlineTriangleRasterizer(),
                new BoundingBoxTriangleRasterizer()));
        tabs.addTab("Отрезки", new JLabel(scaledIcon(DemoImages.lines(), 3)));
        return tabs;
    }

    static JPanel trianglePanel(TriangleRasterizer scanline, TriangleRasterizer boundingBox) {
        JLabel preview = new JLabel(triangleIcon(scanline));
        JRadioButton rows = new JRadioButton("По строкам", true);
        JRadioButton bounds = new JRadioButton("По ограничивающему прямоугольнику");
        rows.addActionListener(event -> preview.setIcon(triangleIcon(scanline)));
        bounds.addActionListener(event -> preview.setIcon(triangleIcon(boundingBox)));

        ButtonGroup algorithms = new ButtonGroup();
        algorithms.add(rows);
        algorithms.add(bounds);
        JPanel controls = new JPanel();
        controls.add(rows);
        controls.add(bounds);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(controls, BorderLayout.NORTH);
        panel.add(preview, BorderLayout.CENTER);
        return panel;
    }

    private static ImageIcon triangleIcon(TriangleRasterizer rasterizer) {
        return scaledIcon(DemoImages.triangles(rasterizer), 2);
    }

    private static ImageIcon scaledIcon(BufferedImage image, int scale) {
        Image enlarged = image.getScaledInstance(image.getWidth() * scale,
                image.getHeight() * scale, Image.SCALE_REPLICATE);
        return new ImageIcon(enlarged);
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
