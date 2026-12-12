package com.jackkai.battleadvisor;

/**
 * Professional motion system with spring physics and easing curves.
 * Inspired by Material Motion, iOS spring animations, and Hallmark design principles.
 */
public final class Animation {
    private Animation() {}

    // ===== Easing Curves =====
    public enum Ease {
        // Material Design standard curves
        STANDARD(0.4, 0.0, 0.2, 1.0),        // Default: ease-out dominant
        DECELERATE(0.0, 0.0, 0.2, 1.0),      // Ease-out only
        ACCELERATE(0.4, 0.0, 1.0, 1.0),      // Ease-in only
        LINEAR(0.0, 0.0, 1.0, 1.0),           // Linear
        
        // Premium curves (Hallmark-style)
        SMOOTH(0.25, 0.1, 0.25, 1.0),        // iOS spring-like
        SNAPPY(0.4, 0.0, 0.2, 1.0),          // Quick response
        GENTLE(0.0, 0.0, 0.2, 1.0),          // Gentle entrance
        EMPHASIZED(0.05, 0.7, 0.1, 1.0),     // Emphasized motion
        
        // Custom premium
        BOUNCE(0.68, -0.55, 0.265, 1.55),    // Overshoot bounce
        ELASTIC(0.175, 0.885, 0.32, 1.275),  // Elastic spring
        ANTICIPATE(0.36, 0.0, 0.66, -0.56);  // Anticipate before action

        private final double x1, y1, x2, y2;
        Ease(double x1, double y1, double x2, double y2) {
            this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
        }
        public double[] getControlPoints() { return new double[]{x1, y1, x2, y2}; }
    }

    // ===== Spring Physics =====
    public static final class SpringConfig {
        public final double stiffness;    // 100-300 typical
        public final double damping;      // 10-30 typical  
        public final double mass;         // 1 typical
        
        public SpringConfig(double stiffness, double damping, double mass) {
            this.stiffness = stiffness; this.damping = damping; this.mass = mass;
        }
        
        public static final SpringConfig GENTLE = new SpringConfig(120, 14, 1);
        public static final SpringConfig SMOOTH = new SpringConfig(180, 18, 1);
        public static final SpringConfig SNAPPY = new SpringConfig(280, 22, 1);
        public static final SpringConfig BOUNCY = new SpringConfig(300, 12, 1);
        public static final SpringConfig STIFF = new SpringConfig(400, 30, 1);
    }

    // ===== Animation State =====
    public static final class AnimatedValue {
        private double current;
        private double target;
        private double velocity;
        private final SpringConfig spring;
        private long lastTime;
        private boolean animating;
        
        public AnimatedValue(double initial, SpringConfig spring) {
            this.current = initial;
            this.target = initial;
            this.velocity = 0;
            this.spring = spring;
            this.lastTime = System.nanoTime();
            this.animating = false;
        }
        
        public void setTarget(double target) {
            this.target = target;
            this.animating = true;
        }
        
        public void setImmediate(double value) {
            this.current = value;
            this.target = value;
            this.velocity = 0;
            this.animating = false;
        }
        
        public double get() { return current; }
        public double getTarget() { return target; }
        public boolean isAnimating() { return animating; }
        
        public void update() {
            long now = System.nanoTime();
            double dt = Math.min((now - lastTime) / 1_000_000_000.0, 1.0 / 60.0); // clamp to 60fps
            lastTime = now;
            
            if (!animating || Math.abs(target - current) < 0.001 && Math.abs(velocity) < 0.001) {
                current = target;
                velocity = 0;
                animating = false;
                return;
            }
            
            // Spring physics: F = -kx - cv
            double displacement = target - current;
            double acceleration = (displacement * spring.stiffness - velocity * spring.damping) / spring.mass;
            velocity += acceleration * dt;
            current += velocity * dt;
            
            // Stop if close enough
            if (Math.abs(target - current) < 0.001 && Math.abs(velocity) < 0.001) {
                current = target;
                velocity = 0;
                animating = false;
            }
        }
        
        public double getVelocity() { return velocity; }
    }
    
    // ===== Bezier Easing =====
    public static double ease(double t, Ease ease) {
        double[] cp = ease.getControlPoints();
        return cubicBezier(t, cp[0], cp[1], cp[2], cp[3]);
    }
    
    private static double cubicBezier(double t, double x1, double y1, double x2, double y2) {
        // Solve cubic bezier for y given x=t using Newton-Raphson
        double x = t;
        for (int i = 0; i < 8; i++) {
            double x3 = 3 * (1 - x) * (1 - x) * x * x1 + 3 * (1 - x) * x * x * x2 + x * x * x;
            double y3 = 3 * (1 - x) * (1 - x) * x * y1 + 3 * (1 - x) * x * x * y2 + x * x * x;
            if (Math.abs(x3 - t) < 0.0001) return y3;
            double dx = 3 * (1 - x) * (1 - x) * x1 + 6 * (1 - x) * x * x2 + 3 * x * x;
            x -= (x3 - t) / dx;
        }
        return 3 * (1 - x) * (1 - x) * x * y1 + 3 * (1 - x) * x * x * y2 + x * x * x;
    }
    
    // ===== Stagger Helper =====
    public static double staggerDelay(int index, int total, double baseDelay, double staggerAmount) {
        return baseDelay + index * staggerAmount;
    }
    
    // ===== Interpolation =====
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
    
    public static int lerp(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }
    
    public static double inverseLerp(double a, double b, double v) {
        return (v - a) / (b - a);
    }
    
    public static double remap(double v, double a1, double b1, double a2, double b2) {
        return lerp(a2, b2, inverseLerp(a1, b1, v));
    }
    
    // ===== Color Animation =====
    public static int lerpColor(int from, int to, double t) {
        int a1 = (from >> 24) & 0xFF;
        int r1 = (from >> 16) & 0xFF;
        int g1 = (from >> 8) & 0xFF;
        int b1 = from & 0xFF;
        int a2 = (to >> 24) & 0xFF;
        int r2 = (to >> 16) & 0xFF;
        int g2 = (to >> 8) & 0xFF;
        int b2 = to & 0xFF;
        int a = lerp(a1, a2, t);
        int r = lerp(r1, r2, t);
        int g = lerp(g1, g2, t);
        int b = lerp(b1, b2, t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    
    // ===== Pulse/Breathe =====
    public static double breathe(double time, double period, double amplitude, double offset) {
        return offset + amplitude * Math.sin(time * 2 * Math.PI / period);
    }
    
    public static double pulse(double time, double frequency) {
        return 1.0 + 0.1 * Math.sin(time * frequency * 2 * Math.PI);
    }
}