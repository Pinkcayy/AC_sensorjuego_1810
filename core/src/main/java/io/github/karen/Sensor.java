package io.github.karen;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;

public class Sensor extends ApplicationAdapter {

    enum State { READY, PLAYING, WIN }

    // Mundo
    private final float W = 800f, H = 480f;
    private OrthographicCamera cam;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font, fontBig;
    private GlyphLayout layout = new GlyphLayout();

    // Colores “arcade”
    private final Color BG_TOP = new Color(0.08f, 0.10f, 0.25f, 1f);
    private final Color BG_BOTTOM = new Color(0.02f, 0.02f, 0.08f, 1f);
    private final Color BALL_FILL = new Color(0.20f, 0.85f, 1f, 1f);
    private final Color BALL_RING = new Color(1f, 1f, 1f, 0.6f);
    private final Color GOAL = new Color(0.20f, 1f, 0.45f, 1f);
    private final Color GOAL_BORDER = new Color(0f, 0.25f, 0.20f, 1f);
    private final Color HUD = new Color(1f, 1f, 1f, 0.95f);
    private final Color ACCENT = new Color(1f, 0.65f, 0.25f, 1f);

    private float x, y, r = 16f, vx, vy;
    private float gx = 700f, gy = 200f, gw = 86f, gh = 86f;
    private float goalPulse = 0f;

    private float sensitivity = 44f;
    private float damping = 0.92f;

    private State state = State.READY;

    private static class P {
        float x, y, vx, vy, life;
        Color c = new Color();
    }
    private Array<P> confetti = new Array<>();

    @Override
    public void create() {
        cam = new OrthographicCamera();
        cam.setToOrtho(false, W, H);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        font = new BitmapFont();
        font.setUseIntegerPositions(false);
        fontBig = new BitmapFont();
        fontBig.getData().setScale(1.6f);

        reset();
    }

    private void reset() {
        x = 80f;
        y = H / 2f;
        vx = vy = 0f;
        state = State.READY;
        confetti.clear();
    }

    @Override
    public void render() {
        float dt = Gdx.graphics.getDeltaTime();
        cam.update();

        if (state == State.READY) {
            if (Gdx.input.justTouched()) state = State.PLAYING;
        } else if (state == State.PLAYING) {
            if (Gdx.input.isPeripheralAvailable(Input.Peripheral.Accelerometer)) {
                float ax = Gdx.input.getAccelerometerX();
                float ay = Gdx.input.getAccelerometerY();
                vx += (-ax) * sensitivity * dt;
                vy += ( ay) * sensitivity * dt;
            }
            vx *= damping; vy *= damping;
            x += vx; y += vy;

            if (x - r < 0) { x = r; vx = -vx * 0.55f; }
            if (x + r > W) { x = W - r; vx = -vx * 0.55f; }
            if (y - r < 0) { y = r; vy = -vy * 0.55f; }
            if (y + r > H) { y = H - r; vy = -vy * 0.55f; }

            goalPulse += dt * 4f;

            boolean overlapX = (x + r > gx) && (x - r < gx + gw);
            boolean overlapY = (y + r > gy) && (y - r < gy + gh);
            if (overlapX && overlapY) {
                state = State.WIN;
                spawnConfetti();
            }
        } else if (state == State.WIN) {
            updateConfetti(dt);
            if (Gdx.input.justTouched()) reset();
        }

        ScreenUtils.clear(BG_BOTTOM);
        shapes.setProjectionMatrix(cam.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(BG_TOP);
        shapes.rect(0, H/2f, W, H/2f);
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        float pulse = (MathUtils.sin(goalPulse) * 0.5f + 0.5f) * 6f; // 0..6
        shapes.setColor(GOAL_BORDER);
        shapes.rect(gx - 3, gy - 3, gw + 6, gh + 6);
        shapes.setColor(GOAL);
        shapes.rect(gx - pulse/2f, gy - pulse/2f, gw + pulse, gh + pulse);

        shapes.setColor(BALL_FILL);
        shapes.circle(x, y, r);
        shapes.setColor(BALL_RING);
        shapes.circle(x, y, r + 4f);
        shapes.end();

        if (state == State.WIN && confetti.size > 0) {
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            for (P p : confetti) {
                shapes.setColor(p.c);
                shapes.rect(p.x, p.y, 3, 3);
            }
            shapes.end();
        }

        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        font.setColor(HUD);

        if (state == State.READY) {
            fontBig.setColor(ACCENT);
            drawCentered(fontBig, "SENSOR MINI JUEGO", H - 60);
            font.setColor(HUD);
            drawCentered(font, "Inclina el celular para mover la bola", H - 100);
            drawCentered(font, "Toca para empezar", 60);
        } else if (state == State.WIN) {
            fontBig.setColor(GOAL);
            drawCentered(fontBig, "¡GANASTE!", H - 70);
            font.setColor(HUD);
            drawCentered(font, "Toca para jugar otra vez", 60);
        } else {
            font.draw(batch, "Meta →", gx - 60, gy + gh + 22);
        }

        if (Gdx.input.isPeripheralAvailable(Input.Peripheral.Accelerometer)) {
            float ax = Gdx.input.getAccelerometerX();
            float ay = Gdx.input.getAccelerometerY();
            float az = Gdx.input.getAccelerometerZ();
            font.draw(batch, String.format("Accel  X: %.2f  Y: %.2f  Z: %.2f", ax, ay, az), 16, 22);
        }

        batch.end();
    }

    private void drawCentered(BitmapFont f, String text, float y) {
        layout.setText(f, text);
        f.draw(batch, layout, (W - layout.width) / 2f, y);
    }

    private void spawnConfetti() {
        for (int i = 0; i < 150; i++) {
            P p = new P();
            p.x = gx + gw / 2f;
            p.y = gy + gh / 2f;
            float a = MathUtils.random(0f, MathUtils.PI2);
            float s = MathUtils.random(70f, 180f);
            p.vx = MathUtils.cos(a) * s;
            p.vy = MathUtils.sin(a) * s;
            p.life = MathUtils.random(0.8f, 1.6f);
            p.c.set(MathUtils.random(), MathUtils.random(), MathUtils.random(), 1f);
            confetti.add(p);
        }
    }

    private void updateConfetti(float dt) {
        for (int i = confetti.size - 1; i >= 0; i--) {
            P p = confetti.get(i);
            p.life -= dt;
            if (p.life <= 0) { confetti.removeIndex(i); continue; }
            p.vy -= 220f * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
        fontBig.dispose();
    }
}
