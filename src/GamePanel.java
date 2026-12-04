import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

/**
 * 游戏主面板：负责状态机、物理更新、关卡生成、碰撞判定与全部绘制。
 * 整局游戏没有使用任何外部素材，恐龙、仙人掌、小鸟、云和地面全部由 Graphics2D 绘制。
 */
public class GamePanel extends JPanel implements ActionListener, KeyListener, MouseListener {

    /** 逻辑分辨率（同时就是窗口尺寸） */
    public static final int W = 960;
    public static final int H = 320;
    /** 地面线的 y 坐标 */
    public static final int GROUND_Y = 268;

    /** 游戏状态 */
    public static final int READY = 0;
    public static final int RUNNING = 1;
    public static final int OVER = 2;
    public static final int PAUSED = 3;

    /** 仿 Chrome 断网恐龙页面的配色 */
    static final Color BG = new Color(0xF7, 0xF7, 0xF7);
    static final Color FG = new Color(0x53, 0x53, 0x53);
    static final Color LIGHT = new Color(0xB0, 0xB0, 0xB0);

    private static final double START_SPEED = 5.4;
    private static final double MAX_SPEED = 13.0;

    private final Timer timer;
    private final Random rnd = new Random();
    private final Dino dino = new Dino();
    private final ArrayList<Obstacle> obstacles = new ArrayList<Obstacle>();
    private final ArrayList<Cloud> clouds = new ArrayList<Cloud>();

    private int state = READY;
    private double speed = START_SPEED;
    private double distance = 0;
    private int score = 0;
    private int highScore = 0;
    /** 距离下一个障碍物出现还剩多少像素 */
    private double nextSpawn = 380;
    /** 地面碎石纹理的滚动偏移，按 40 循环 */
    private double groundOffset = 0;
    /** 撞击后的闪烁倒计时 */
    private int flashTimer = 0;

    /** 固定逻辑步长：一帧按 60Hz 计，与渲染帧率解耦，保证不同机器速度一致 */
    private static final double STEP_NANO = 1000000000.0 / 60.0;
    private double accumulator = 0;
    private long lastNano = System.nanoTime();

    private final File scoreFile = new File(System.getProperty("user.home"), ".dino-run-highscore");

    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(BG);
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);
        timer = new Timer(1000 / 60, this);
        highScore = loadHighScore();
        reset();
    }

    /** 启动渲染循环 */
    public void start() {
        timer.start();
    }

    private void reset() {
        obstacles.clear();
        clouds.clear();
        dino.reset(72);
        speed = START_SPEED;
        distance = 0;
        score = 0;
        nextSpawn = 380;
        groundOffset = 0;
        flashTimer = 0;
        state = READY;
        accumulator = 0;
        lastNano = System.nanoTime();
        for (int i = 0; i < 3; i++) {
            clouds.add(new Cloud(80 + rnd.nextInt(W - 160), 34 + rnd.nextInt(86)));
        }
    }

    // ------------------------------------------------------------------
    // 每帧更新
    // ------------------------------------------------------------------

    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = now - lastNano;
        lastNano = now;
        if (dt > 200000000.0) {
            dt = 200000000.0;   // 系统卡顿或休眠后最多补 0.2 秒，避免瞬移
        }

        if (state == RUNNING) {
            accumulator += dt;
            int guard = 0;
            while (accumulator >= STEP_NANO && guard < 8) {
                updateRunning();
                accumulator -= STEP_NANO;
                guard++;
                if (state != RUNNING) {
                    accumulator = 0;
                    break;
                }
            }
            if (guard >= 8) {
                accumulator = 0;
            }
        } else {
            accumulator = 0;
            if (state == OVER) {
                if (flashTimer > 0) {
                    flashTimer--;
                }
            }
            // READY / PAUSED / OVER：让恐龙原地摆动腿，画面不至于呆滞
            dino.tickIdle();
        }
        repaint();
    }

    private void updateRunning() {
        distance += speed;
        groundOffset += speed;
        if (groundOffset >= 40) {
            groundOffset -= 40;
        }

        score = (int) (distance / 10.0);
        speed = Math.min(MAX_SPEED, START_SPEED + distance / 2600.0);

        dino.update();

        // 云朵：视差滚动
        for (int i = clouds.size() - 1; i >= 0; i--) {
            Cloud c = clouds.get(i);
            c.x -= speed * 0.42;
            if (c.x + c.w < -20) {
                clouds.remove(i);
            }
        }
        if (clouds.size() < 4 && rnd.nextInt(90) == 0) {
            clouds.add(new Cloud(W + 30, 30 + rnd.nextInt(92)));
        }

        // 障碍物：按距离生成
        nextSpawn -= speed;
        if (nextSpawn <= 0) {
            spawnObstacle();
        }
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obstacle o = obstacles.get(i);
            o.update(speed);
            if (o.x + o.w < -60) {
                obstacles.remove(i);
            }
        }

        // 碰撞检测
        for (int i = 0; i < obstacles.size(); i++) {
            Obstacle o = obstacles.get(i);
            if (dino.hits(o)) {
                state = OVER;
                flashTimer = 45;
                dino.dead = true;
                if (score > highScore) {
                    highScore = score;
                    saveHighScore(score);
                }
                return;
            }
        }
    }

    private void spawnObstacle() {
        int pick = rnd.nextInt(10);
        if (pick < 4) {
            obstacles.add(Obstacle.smallCactus(W + 30, 1 + rnd.nextInt(3)));
        } else if (pick < 7) {
            obstacles.add(Obstacle.largeCactus(W + 30, 1 + rnd.nextInt(2)));
        } else {
            obstacles.add(Obstacle.bird(W + 30, rnd.nextInt(3) == 0));
        }
        // 间隔随速度增大，保证足够的反应时间
        double minGap = 250 + speed * 20;
        double maxGap = 420 + speed * 26;
        nextSpawn = minGap + rnd.nextDouble() * (maxGap - minGap);
    }

    // ------------------------------------------------------------------
    // 键盘 / 鼠标
    // ------------------------------------------------------------------

    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            if (state == READY) {
                state = RUNNING;
            } else if (state == OVER) {
                reset();
                state = RUNNING;
            } else if (state == PAUSED) {
                state = RUNNING;
            } else {
                dino.jump();
            }
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            if (state == RUNNING) {
                dino.duck(true);
            }
        } else if (code == KeyEvent.VK_P) {
            if (state == RUNNING) {
                state = PAUSED;
            } else if (state == PAUSED) {
                state = RUNNING;
            }
            lastNano = System.nanoTime();
            accumulator = 0;
        } else if (code == KeyEvent.VK_R) {
            reset();
        }
    }

    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            dino.duck(false);
        } else if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            // 提前松手 = 小跳（和网页版一样的操作手感）
            dino.cutJump();
        }
    }

    public void keyTyped(KeyEvent e) {
        // 不需要
    }

    public void mousePressed(MouseEvent e) {
        requestFocusInWindow();
        if (state == READY) {
            state = RUNNING;
        } else if (state == OVER) {
            reset();
            state = RUNNING;
        } else if (state == RUNNING) {
            dino.jump();
        }
    }

    public void mouseClicked(MouseEvent e) { }

    public void mouseReleased(MouseEvent e) { }

    public void mouseEntered(MouseEvent e) { }

    public void mouseExited(MouseEvent e) { }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    public void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();

        drawClouds(g);
        drawGround(g);
        // 撞击瞬间让恐龙闪两下，反馈更明显
        boolean blink = flashTimer > 0 && (flashTimer % 10) < 5;
        if (!blink) {
            dino.draw(g);
        }
        for (int i = 0; i < obstacles.size(); i++) {
            obstacles.get(i).draw(g);
        }
        drawHud(g);
        drawOverlay(g);

        g.dispose();
    }

    private void drawClouds(Graphics2D g) {
        for (int i = 0; i < clouds.size(); i++) {
            clouds.get(i).draw(g);
        }
    }

    private void drawGround(Graphics2D g) {
        g.setColor(FG);
        g.fillRect(0, GROUND_Y, W, 2);

        g.setColor(LIGHT);
        int step = 40;
        int count = W / step + 2;
        for (int i = 0; i < count; i++) {
            int x = (int) (i * step - groundOffset) + 8;
            g.fillRect(x, GROUND_Y + 9, 7, 2);
            g.fillRect(x + 17, GROUND_Y + 17, 3, 2);
            g.fillRect(x + 30, GROUND_Y + 13, 4, 2);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("Monospaced", Font.BOLD, 17));

        FontMetrics fm = g.getFontMetrics();
        int right = W - 26;

        String sc = String.format("%05d", score);
        String hs = String.format("HI %05d", highScore);

        g.setColor(FG);
        g.drawString(sc, right - fm.stringWidth(sc), 36);

        g.setColor(LIGHT);
        g.drawString(hs, right - fm.stringWidth(sc) - 22 - fm.stringWidth(hs), 36);

        if (state == PAUSED) {
            g.setColor(FG);
            g.setFont(new Font("Monospaced", Font.BOLD, 15));
            g.drawString("PAUSED", 26, 36);
        }
    }

    private void drawOverlay(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (state == READY) {
            g.setFont(new Font("Monospaced", Font.BOLD, 22));
            String title = "按 空格 / ↑ 开始奔跑";
            FontMetrics fm = g.getFontMetrics();
            g.setColor(FG);
            g.drawString(title, (W - fm.stringWidth(title)) / 2, 132);

            g.setFont(new Font("Monospaced", Font.PLAIN, 14));
            String tip = "↓ 下蹲躲小鸟    P 暂停    R 重开";
            fm = g.getFontMetrics();
            g.setColor(LIGHT);
            g.drawString(tip, (W - fm.stringWidth(tip)) / 2, 162);
        } else if (state == OVER) {
            g.setColor(new Color(0xF7, 0xF7, 0xF7, 210));
            g.fillRect(0, 96, W, 96);

            g.setFont(new Font("Monospaced", Font.BOLD, 26));
            String over = "GAME OVER";
            FontMetrics fm = g.getFontMetrics();
            g.setColor(FG);
            g.drawString(over, (W - fm.stringWidth(over)) / 2, 132);

            g.setFont(new Font("Monospaced", Font.PLAIN, 15));
            String tip = "得分 " + score + "    最高 " + highScore + "    按空格再战";
            fm = g.getFontMetrics();
            g.drawString(tip, (W - fm.stringWidth(tip)) / 2, 164);
        }
    }

    // ------------------------------------------------------------------
    // 最高分持久化（失败不影响游戏）
    // ------------------------------------------------------------------

    private int loadHighScore() {
        BufferedReader reader = null;
        try {
            if (!scoreFile.exists()) {
                return 0;
            }
            reader = new BufferedReader(new FileReader(scoreFile));
            String line = reader.readLine();
            return line == null ? 0 : Integer.parseInt(line.trim());
        } catch (Exception ignore) {
            return 0;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignore) {
                }
            }
        }
    }

    private void saveHighScore(int value) {
        FileWriter writer = null;
        try {
            writer = new FileWriter(scoreFile);
            writer.write(Integer.toString(value));
        } catch (Exception ignore) {
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException ignore) {
                }
            }
        }
    }
}
