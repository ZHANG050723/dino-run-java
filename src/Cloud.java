import java.awt.Color;
import java.awt.Graphics2D;

/**
 * 背景云朵：视差滚动，纯装饰，不参与碰撞。
 */
public class Cloud {

    private static final Color COLOR = new Color(0xDC, 0xDC, 0xDC);

    public double x;
    public double y;
    public final double w = 46;
    public final double h = 18;

    public Cloud(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void draw(Graphics2D g) {
        g.setColor(COLOR);
        int ix = (int) x;
        int iy = (int) y;
        g.fillRect(ix + 12, iy, 18, 5);
        g.fillRect(ix + 4, iy + 5, 32, 5);
        g.fillRect(ix, iy + 10, 42, 4);
        g.fillRect(ix + 8, iy + 14, 28, 4);
    }
}
