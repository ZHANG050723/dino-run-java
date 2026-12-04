import java.awt.Color;
import java.awt.Graphics2D;

/**
 * 障碍物：仙人掌（矮/高，可连成一排）与低空小鸟，全部用矩形绘制。
 */
public class Obstacle {

    public static final int SMALL = 0;
    public static final int LARGE = 1;
    public static final int BIRD = 2;

    private static final Color BODY = new Color(0x53, 0x53, 0x53);

    public final int kind;
    public double x;
    public double y;
    public double w;
    public double h;

    private int count = 1;
    private int wingTick = 0;
    private boolean high = false;

    private Obstacle(int kind, double x, double y, double w, double h) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** 一丛矮仙人掌 */
    public static Obstacle smallCactus(double x, int count) {
        double unitW = 20;
        double unitH = 36;
        double gap = 8;
        Obstacle o = new Obstacle(SMALL, x, GamePanel.GROUND_Y - unitH,
                count * unitW + (count - 1) * gap, unitH);
        o.count = count;
        return o;
    }

    /** 一丛高仙人掌 */
    public static Obstacle largeCactus(double x, int count) {
        double unitW = 26;
        double unitH = 52;
        double gap = 10;
        Obstacle o = new Obstacle(LARGE, x, GamePanel.GROUND_Y - unitH,
                count * unitW + (count - 1) * gap, unitH);
        o.count = count;
        return o;
    }

    /** 小鸟：低空那只必须下蹲通过，高空那只只是装饰 */
    public static Obstacle bird(double x, boolean high) {
        double h = 30;
        double y = GamePanel.GROUND_Y - (high ? 118 : 62);
        Obstacle o = new Obstacle(BIRD, x, y, 50, h);
        o.high = high;
        return o;
    }

    public void update(double speed) {
        x -= speed;
        wingTick++;
    }

    private int wingFrame() {
        return (wingTick / 8) % 2;
    }

    public void draw(Graphics2D g) {
        g.setColor(BODY);
        if (kind == BIRD) {
            drawBird(g);
        } else if (kind == SMALL) {
            drawSmall(g);
        } else {
            drawLarge(g);
        }
    }

    private void drawSmall(Graphics2D g) {
        int ox = (int) x;
        int oy = (int) y;
        for (int i = 0; i < count; i++) {
            int ux = ox + i * 28;  // 20(宽) + 8(间距)
            // 主干
            g.fillRect(ux + 6, oy + 0, 7, 36);
            // 左臂（与主干之间留一条缝隙，形成经典仙人掌轮廓）
            g.fillRect(ux + 0, oy + 12, 5, 14);
            g.fillRect(ux + 4, oy + 22, 6, 4);
            // 右臂
            g.fillRect(ux + 15, oy + 6, 5, 14);
            g.fillRect(ux + 13, oy + 16, 6, 4);
        }
    }

    private void drawLarge(Graphics2D g) {
        int ox = (int) x;
        int oy = (int) y;
        for (int i = 0; i < count; i++) {
            int ux = ox + i * 36;  // 26(宽) + 10(间距)
            // 主干
            g.fillRect(ux + 9, oy + 0, 9, 52);
            // 左臂
            g.fillRect(ux + 1, oy + 16, 6, 20);
            g.fillRect(ux + 5, oy + 31, 8, 5);
            // 右臂
            g.fillRect(ux + 20, oy + 8, 6, 22);
            g.fillRect(ux + 17, oy + 25, 8, 5);
        }
    }

    private void drawBird(Graphics2D g) {
        int bx = (int) x;
        int by = (int) y;
        boolean wingsUp = wingFrame() == 0;

        // 身体
        g.fillRect(bx + 16, by + 15, 20, 8);
        // 头
        g.fillRect(bx + 33, by + 9, 10, 9);
        // 尖嘴
        g.fillRect(bx + 43, by + 12, 7, 4);
        // 尾羽
        g.fillRect(bx + 8, by + 16, 9, 6);

        if (wingsUp) {
            g.fillRect(bx + 14, by + 2, 17, 6);
            g.fillRect(bx + 9, by + 7, 8, 4);
        } else {
            g.fillRect(bx + 14, by + 21, 17, 6);
            g.fillRect(bx + 9, by + 18, 8, 4);
        }
    }
}
