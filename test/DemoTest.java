import cg.demo.DemoImages;
import cg.raster.BoundingBoxTriangleRasterizer;
import cg.raster.PixelSurface;
import cg.raster.TriangleRasterizer;
import cg.raster.Vertex;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class DemoTest {
    public static void main(String[] args) throws Exception {
        BufferedImage triangles = DemoImages.triangles();
        check(triangles.getRGB(129, 174) == new Color(85, 85, 85).getRGB(), "RGB centroid");
        BufferedImage alternative = DemoImages.triangles(new BoundingBoxTriangleRasterizer());
        for (int y = 0; y < triangles.getHeight(); y++) {
            for (int x = 0; x < triangles.getWidth(); x++) {
                if (alternative.getRGB(x, y) != triangles.getRGB(x, y)) {
                    throw new AssertionError("Different triangle images at (" + x + ", " + y + ")");
                }
            }
        }
        BufferedImage lines = DemoImages.lines();
        check(lines.getRGB(128, 96) == Color.WHITE.getRGB(), "Point at the center");

        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        Rasterization.fillTriangle(image, 0, 0, Color.RED, 3, 0, Color.GREEN, 0, 3, Color.BLUE);
        check(image.getRGB(1, 1) == 0xff555555, "Legacy triangle API");
        Rasterization.drawLine(image, 0, 1, Color.RED, 2, 1, Color.BLUE);
        check(image.getRGB(1, 1) == 0xff800080, "Legacy line API");

        SwingUtilities.invokeAndWait(() -> {
            JTabbedPane tabs = Main.createTabs();
            check(tabs.getTabCount() == 2 && tabs.getSelectedIndex() == 0, "Initial tab");
            check("Треугольники".equals(tabs.getTitleAt(0)), "Triangle tab title");
            JPanel trianglePanel = (JPanel) tabs.getSelectedComponent();
            verifyIcon(preview(trianglePanel).getIcon());
            tabs.setSelectedIndex(1);
            check("Отрезки".equals(tabs.getTitleAt(1)), "Line tab title");
            verifyIcon(((JLabel) tabs.getSelectedComponent()).getIcon());
            testAlgorithmSwitch();
        });
        System.out.println("Demo and compatibility tests passed.");
    }

    private static void testAlgorithmSwitch() {
        CountingRasterizer first = new CountingRasterizer();
        CountingRasterizer second = new CountingRasterizer();
        JPanel panel = Main.trianglePanel(first, second);
        BorderLayout layout = (BorderLayout) panel.getLayout();
        JPanel buttons = (JPanel) layout.getLayoutComponent(BorderLayout.NORTH);
        JRadioButton rows = (JRadioButton) buttons.getComponent(0);
        JRadioButton bounds = (JRadioButton) buttons.getComponent(1);
        JLabel preview = preview(panel);
        Icon initialImage = preview.getIcon();
        check(rows.isSelected() && first.calls == 4 && second.calls == 0, "Default renderer");

        bounds.doClick(0);
        check(bounds.isSelected() && !rows.isSelected(), "Alternative selected");
        check(first.calls == 4 && second.calls == 4, "Alternative received all four triangles");
        check(preview.getIcon() != initialImage, "Redrawn image displayed");

        rows.doClick(0);
        check(rows.isSelected() && first.calls == 8 && second.calls == 4, "Switched back");
    }

    private static final class CountingRasterizer implements TriangleRasterizer {
        private int calls;

        @Override
        public void render(PixelSurface target, Vertex a, Vertex b, Vertex c) {
            calls++;
        }
    }

    private static JLabel preview(JPanel panel) {
        BorderLayout layout = (BorderLayout) panel.getLayout();
        return (JLabel) layout.getLayoutComponent(BorderLayout.CENTER);
    }

    private static void verifyIcon(Icon icon) {
        check(icon.getIconWidth() == 768 && icon.getIconHeight() == 576, "Scaled image");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
