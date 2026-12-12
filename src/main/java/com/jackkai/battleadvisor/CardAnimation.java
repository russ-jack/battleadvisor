package com.jackkai.battleadvisor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;

import java.util.*;
import java.util.function.DoubleUnaryOperator;

/**
 * 3D Card Animation System for Team Optimizer.
 * Provides CSS-like 3D animations using Minecraft's GuiGraphics.
 */
public final class CardAnimation {
    private CardAnimation() {}

    // ===== Spring Configuration =====
    public static final class SpringConfig {
        public final double stiffness;
        public final double damping;
        public final double mass;

        public SpringConfig(double stiffness, double damping, double mass) {
            this.stiffness = stiffness;
            this.damping = damping;
            this.mass = mass;
        }

        public static final SpringConfig GENTLE = new SpringConfig(120, 14, 1);
        public static final SpringConfig SMOOTH = new SpringConfig(180, 18, 1);
        public static final SpringConfig SNAPPY = new SpringConfig(280, 22, 1);
        public static final SpringConfig BOUNCY = new SpringConfig(300, 12, 1);
        public static final SpringConfig STIFF = new SpringConfig(400, 30, 1);
    }

    // ===== Animated Value =====
    public static class AnimatedValue {
        private double current = 0;
        private double target = 0;
        private double velocity = 0;
        private long lastTime = System.nanoTime();
        private final SpringConfig config;

        public AnimatedValue(double initial, SpringConfig config) {
            this.current = initial;
            this.target = initial;
            this.config = config;
        }

        public void setTarget(double target) {
            this.target = target;
        }

        public void setImmediate(double value) {
            this.current = value;
            this.target = value;
        }

        public double get() { return current; }

        public void update() {
            long now = System.nanoTime();
            double dt = Math.min((now - lastTime) / 1_000_000_000.0, 1.0 / 60.0);
            lastTime = now;

            double displacement = target - current;
            double acceleration = (displacement * config.stiffness - velocity * config.damping) / config.mass;
            velocity += acceleration * dt;
            current += velocity * dt;

            if (Math.abs(current - target) < 0.001 && Math.abs(velocity) < 0.001) {
                current = target;
                velocity = 0;
            }
        }

        public boolean isAnimating() {
            return Math.abs(current - target) > 0.001 || Math.abs(velocity) > 0.001;
        }
    }

    // ===== Easing Functions =====
    public enum Ease {
        LINEAR(t -> t),
        EASE_OUT_CUBIC(t -> 1 - Math.pow(1 - t, 3)),
        EASE_OUT_QUART(t -> 1 - Math.pow(1 - t, 4)),
        EASE_OUT_QUINT(t -> 1 - Math.pow(1 - t, 5)),
        EASE_OUT_EXPO(t -> t == 1 ? 1 : 1 - Math.pow(2, -10 * t)),
        EASE_OUT_CIRC(t -> Math.sqrt(1 - Math.pow(t - 1, 2))),
        EASE_OUT_BACK(t -> 1 + 2.70158 * Math.pow(t - 1, 3) + 1.70158 * Math.pow(t - 1, 2)),
        EASE_OUT_ELASTIC(t -> {
            if (t == 0) return 0;
            if (t == 1) return 1;
            return Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI) / 3) + 1;
        }),
        EASE_OUT_BOUNCE(t -> {
            if (t < 1 / 2.75) return 7.5625 * t * t;
            else if (t < 2 / 2.75) return 7.5625 * (t -= 1.5 / 2.75) * t + 0.75;
            else if (t < 2.5 / 2.75) return 7.5625 * (t -= 2.25 / 2.75) * t + 0.9375;
            else return 7.5625 * (t -= 2.625 / 2.75) * t + 0.984375;
        });

        private final DoubleUnaryOperator function;
        Ease(DoubleUnaryOperator fn) { this.function = fn; }
        public double apply(double t) { return function.applyAsDouble(t); }
    }

    // ===== Animation State =====
    public static class Animator {
        private double progress = 0;
        private double target = 0;
        private double velocity = 0;
        private long lastTime = System.nanoTime();
        private boolean animating = false;
        private final double stiffness;
        private final double damping;
        private final double mass;

        public Animator(double stiffness, double damping, double mass) {
            this.stiffness = stiffness;
            this.damping = damping;
            this.mass = mass;
        }

        public void setTarget(double target) {
            this.target = target;
            this.animating = true;
        }

        public void setImmediate(double value) {
            this.progress = value;
            this.target = value;
            this.velocity = 0;
            this.animating = false;
        }

        public double getProgress() { return progress; }
        public boolean isAnimating() { return animating; }

        public void update() {
            long now = System.nanoTime();
            double dt = Math.min((now - lastTime) / 1_000_000_000.0, 1.0 / 60.0);
            lastTime = now;

            if (!animating) return;

            double displacement = target - progress;
            double acceleration = (displacement * stiffness - velocity * 15) / mass;
            velocity += acceleration * dt;
            progress += velocity * dt;

            if (Math.abs(progress - target) < 0.001 && Math.abs(velocity) < 0.001) {
                progress = target;
                velocity = 0;
                animating = false;
            }
        }

        public static Animator gentle() { return new Animator(120, 14, 1); }
        public static Animator smooth() { return new Animator(180, 18, 1); }
        public static Animator snappy() { return new Animator(280, 22, 1); }
        public static Animator bouncy() { return new Animator(300, 12, 1); }
        public static Animator stiff() { return new Animator(400, 30, 1); }
    }

    // ===== 3D Card Renderer =====
    public static class Card3D {
        private final Animator rotateX = new Animator(180, 20, 1);
        private final Animator rotateY = new Animator(180, 20, 1);
        private final Animator scale = new Animator(200, 18, 1);
        private final Animator translateZ = new Animator(200, 18, 1);
        private final Animator opacity = new Animator(200, 18, 1);
        private final Animator glow = new Animator(200, 18, 1);

        private boolean isHovered = false;
        private boolean isSelected = false;
        private float baseX, baseY;
        private float cardWidth, cardHeight;

        public void setHovered(boolean hovered) {
            this.isHovered = hovered;
            if (hovered) {
                rotateX.setTarget(-5);
                rotateY.setTarget(5);
                scale.setTarget(1.05);
                translateZ.setTarget(8);
                glow.setTarget(1);
            } else {
                rotateX.setTarget(0);
                rotateY.setTarget(0);
                scale.setTarget(1);
                translateZ.setTarget(0);
                glow.setTarget(0);
            }
        }

        public void setSelected(boolean selected) {
            this.isSelected = selected;
        }

        public void setPosition(float x, float y, float w, float h) {
            this.baseX = x;
            this.baseY = y;
            this.cardWidth = w;
            this.cardHeight = h;
        }

        public void update() {
            rotateX.update();
            rotateY.update();
            scale.update();
            translateZ.update();
            opacity.update();
            glow.update();
        }

        public void render(GuiGraphics g, Runnable contentRenderer) {
            contentRenderer.run();
        }

        public boolean isAnimating() {
            return rotateX.isAnimating() || rotateY.isAnimating() || scale.isAnimating() ||
                   translateZ.isAnimating() || opacity.isAnimating() || glow.isAnimating();
        }
    }

    // ===== Staggered Entrance Animation (NO THREADS - time-based) =====
    public static class StaggeredList {
        private final List<Animator> animators = new ArrayList<>();
        private final double staggerDelay;
        private final Ease ease;
        private long startTime = 0;
        private boolean started = false;

        public StaggeredList(int count, double staggerDelay, Ease ease) {
            this.staggerDelay = staggerDelay;
            this.ease = ease;
            for (int i = 0; i < count; i++) {
                animators.add(new Animator(200, 18, 1));
            }
        }

        public void start() {
            if (started) return;
            started = true;
            startTime = System.currentTimeMillis();
        }

        /**
         * Update animations based on elapsed time (NO THREADS).
         * Each card starts after its stagger delay.
         */
        public void update() {
            if (!started) return;

            long elapsed = System.currentTimeMillis() - startTime;

            for (int i = 0; i < animators.size(); i++) {
                // Start animation when its delay has passed
                if (elapsed >= staggerDelay * i) {
                    animators.get(i).setTarget(1);
                }
                animators.get(i).update();
            }
        }

        public double getProgress(int index) {
            if (index >= 0 && index < animators.size()) {
                return animators.get(index).getProgress();
            }
            return 0;
        }

        public boolean isAnimating() {
            return animators.stream().anyMatch(Animator::isAnimating);
        }

        /**
         * Reset animation (for reuse without creating new threads).
         */
        public void reset() {
            started = false;
            startTime = 0;
            for (Animator a : animators) {
                a.setImmediate(0);
            }
        }
    }

    // ===== Particle/Burst Effects =====
    public static class ParticleBurst {
        private static class Particle {
            float x, y, vx, vy, life, maxLife;
            int color;

            Particle(float x, float y, float vx, float vy, float life, float maxLife, int color) {
                this.x = x; this.y = y; this.vx = vx; this.vy = vy;
                this.life = life; this.maxLife = maxLife; this.color = color;
            }
        }

        private final List<Particle> particles = new ArrayList<>();

        public void burst(float cx, float cy, int count, int color) {
            for (int i = 0; i < count; i++) {
                double angle = Math.random() * Math.PI * 2;
                float speed = 2 + (float) Math.random() * 3;
                particles.add(new Particle(cx, cy, 
                    (float) (Math.cos(angle) * speed),
                    (float) (Math.sin(angle) * speed),
                    0, 1.0f, color));
            }
        }

        public void update() {
            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.life += 0.02f;
                if (p.life >= p.maxLife) {
                    it.remove();
                    continue;
                }
                p.x += p.vx * 0.98f;
                p.y += p.vy * 0.98f;
                p.vy += 0.05f;
            }
        }

        public void render(GuiGraphics g) {
            for (var p : particles) {
                float alpha = 1 - p.life / p.maxLife;
                int c = (p.color & 0xFFFFFF) | ((int) (255 * alpha) << 24);
                g.fill((int)p.x - 2, (int)p.y - 2, (int)p.x + 2, (int)p.y + 2, c);
            }
        }

        public boolean hasParticles() { return !particles.isEmpty(); }
    }
}