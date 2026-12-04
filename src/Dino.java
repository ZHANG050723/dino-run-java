import java.awt.Color;
import java.awt.Graphics2D;

/**
 * 小恐龙：负责自身的物理（跳跃、重力、下蹲）以及用矩形拼出的像素风造型。
 */
public class Dino {

    /** 每帧重力加速度 */
    private static final double GRAVITY = 0.68;
    /** 起跳初速度（向上为负）：跳跃最高点约 90 像素，滞空约 0.55 秒 */
    private static final double JUMP_V = -11.2;

    private static final double STAND_W = 44;
    private static final double STAND_H = 47;
    private static final double DUCK_W = 58;
    private static final double DUCK_H = 28;

    private static final Color BODY = new Color(0x53, 0x53, 0x53);

    public double x;
    public double y;
    public double vy;
    public boolean onGround = true;
    public boolean ducking = false;
    public boolean dead = false;

    private int tick = 0;

    public Dino() {
        reset(72);
    }

    public void reset(double startX) {
        x = startX;
        vy = 0;
        onGround = true;
        ducking = false;
        dead = false;
        y = GamePanel.GROUND_Y - STAND_H;
        tick = 0;
    }

    public double w() {
        return ducking ? DUCK_W : STAND_W;
    }

    public double h() {
        return ducking ? DUCK_H : STAND_H;
    }

    private double groundTop() {
        return GamePanel.GROUND_Y - h();
    }

    // ------------------------------------------------------------------
    // 操作
    // ------------------------------------------------------------------

    public void jump() {
        if (onGround) {
            vy = JUMP_V;
            onGround = false;
            ducking = false;
            y = groundTop() - 1;
        }
    }

    /** 松开跳跃键时削减上升速度，形成“小跳”手感 */
    public void cutJump() {
        if (!onGround && vy < -5.5) {
            vy = -5.5;
        }
    }

    public void duck(boolean value) {
        if (ducking == value) {
            return;
        }
        ducking = value;
        if (onGround) {
            // 站姿高度变化后重新贴地
            y = groundTop();
        } else if (value && vy < 0) {
            vy = Math.max(vy, -4.5);
        }
    }

    // ------------------------------------------------------------------
    // 每帧物理
    // ------------------------------------------------------------------

    public void update() {
        tick++;
        if (!onGround) {
            vy += GRAVITY * (ducking ? 1.8 : 1.0);
            y += vy;
            double top = groundTop();
            if (y >= top) {
                y = top;
                vy = 0;
                onGround = true;
            }
        } else {
            y = groundTop();
        }
    }

    /** 待机时也让腿部轻微摆动 */
    public void tickIdle() {
        tick++;
    }

    /** 与障碍物做 AABB 判定（留一点宽容边界，避免“擦边就死”的挫败感） */
    public boolean hits(Obstacle o) {
        double hx = x + 6;
        double hy = y + 4;
        double hw = w() - 12;
        double hh = h() - 6;
        return hx < o.x + o.w - 2
                && hx + hw > o.x + 2
                && hy < o.y + o.h - 2
                && hy + hh > o.y + 2;
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    public void draw(Graphics2D g) {
        g.setColor(BODY);
        if (ducking) {
            drawDuck(g);
        } else {
            drawStand(g);
        }
        if (dead) {
            drawDeadEye(g);
        }
    }

    private void rect(Graphics2D g, int ox, int oy, int dx, int dy, int dw, int dh) {
        g.fillRect(ox + dx, oy + dy, dw, dh);
    }

    private void drawStand(Graphics2D g) {
        int ox = (int) x;
        int oy = (int) y;
        int frame = (tick / 5) % 2;

        g.setColor(BODY);
        // 尾巴（向左翘起）
        rect(g, ox, oy, 2, 27, 7, 6);
        rect(g, ox, oy, 6, 21, 9, 8);
        // 躯干
        rect(g, ox, oy, 10, 20, 21, 18);
        // 脖子
        rect(g, ox, oy, 21, 12, 9, 10);
        // 脑袋
        rect(g, ox, oy, 26, 2, 18, 11);
        // 下颚 / 嘴巴
        rect(g, ox, oy, 34, 13, 10, 4);
        // 小短手
        rect(g, ox, oy, 30, 30, 8, 4);

        // 眼睛（用背景色挖空）
        g.setColor(GamePanel.BG);
        rect(g, ox, oy, 38, 5, 4, 4);

        g.setColor(BODY);
        if (onGround) {
            if (frame == 0) {
                rect(g, ox, oy, 12, 38, 7, 9);
                rect(g, ox, oy, 23, 38, 6, 5);
                rect(g, ox, oy, 23, 43, 10, 3);
            } else {
                rect(g, ox, oy, 12, 38, 7, 5);
                rect(g, ox, oy, 8, 43, 10, 3);
                rect(g, ox, oy, 23, 38, 6, 9);
            }
        } else {
            // 空中：两条腿收起
            rect(g, ox, oy, 12, 38, 7, 7);
            rect(g, ox, oy, 23, 38, 6, 7);
        }
    }

    private void drawDuck(Graphics2D g) {
        int ox = (int) x;
        int oy = (int) y;

        g.setColor(BODY);
        // 尾巴
        rect(g, ox, oy, 0, 12, 9, 8);
        // 贴地的身体
        rect(g, ox, oy, 5, 13, 32, 15);
        // 伸到前面的头
        rect(g, ox, oy, 32, 6, 20, 12);
        // 嘴
        rect(g, ox, oy, 43, 18, 12, 4);
        // 脖子与身体衔接
        rect(g, ox, oy, 29, 14, 8, 10);

        // 眼睛
        g.setColor(GamePanel.BG);
        rect(g, ox, oy, 46, 9, 4, 4);
    }

    private void drawDeadEye(Graphics2D g) {
        int ox = (int) x;
        int oy = (int) y;
        g.setColor(GamePanel.BG);
        if (ducking) {
            rect(g, ox, oy, 45, 8, 6, 6);
            g.setColor(BODY);
            rect(g, ox, oy, 45, 10, 6, 2);
        } else {
            rect(g, ox, oy, 37, 4, 6, 6);
            g.setColor(BODY);
            rect(g, ox, oy, 37, 6, 6, 2);
        }
    }
}
