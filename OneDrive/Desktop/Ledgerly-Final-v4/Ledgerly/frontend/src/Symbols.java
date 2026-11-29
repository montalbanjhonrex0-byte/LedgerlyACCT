import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

final class Symbols {
    private Symbols() {}

    private abstract static class Drawn implements Icon {
        final int size;
        final Color color;
        Drawn(int size, Color color) { this.size = size; this.color = color; }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.setColor(color);
            draw(g2);
            g2.dispose();
        }
        abstract void draw(Graphics2D g);
        BasicStroke stroke(float width) { return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); }
    }

    static Icon close(int size, Color color) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float m = size * 0.2f;
                g.setStroke(stroke(Math.max(1.6f, size / 8f)));
                g.draw(new java.awt.geom.Line2D.Float(m, m, size - m, size - m));
                g.draw(new java.awt.geom.Line2D.Float(size - m, m, m, size - m));
            }
        };
    }

    static Icon arrowDown(int size, Color color) {
        return triangle(size, color, 0);
    }

    static Icon arrowLeft(int size, Color color) {
        return triangle(size, color, 1);
    }

    static Icon arrowRight(int size, Color color) {
        return triangle(size, color, 2);
    }

    private static Icon triangle(int size, Color color, int direction) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float a = size * 0.2f, b = size * 0.8f, mid = size / 2f, tip = size * 0.7f, base = size * 0.3f;
                Path2D p = new Path2D.Float();
                if (direction == 0) { p.moveTo(a, base); p.lineTo(b, base); p.lineTo(mid, tip); }
                else if (direction == 1) { p.moveTo(tip, a); p.lineTo(tip, b); p.lineTo(base, mid); }
                else { p.moveTo(base, a); p.lineTo(base, b); p.lineTo(tip, mid); }
                p.closePath();
                g.fill(p);
            }
        };
    }

    static Icon calendar(int size, Color color) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float s = size, pad = s * 0.1f, top = s * 0.2f;
                g.setStroke(stroke(Math.max(1.3f, s / 11f)));
                g.draw(new RoundRectangle2D.Float(pad, top, s - 2 * pad, s - top - pad, s * 0.18f, s * 0.18f));
                g.fill(new RoundRectangle2D.Float(pad, top, s - 2 * pad, s * 0.22f, 2, 2));
                g.draw(new java.awt.geom.Line2D.Float(s * 0.3f, pad * 0.5f, s * 0.3f, top + s * 0.08f));
                g.draw(new java.awt.geom.Line2D.Float(s * 0.7f, pad * 0.5f, s * 0.7f, top + s * 0.08f));
                float d = s * 0.11f;
                for (int r = 0; r < 2; r++)
                    for (int c = 0; c < 3; c++)
                        g.fill(new java.awt.geom.Rectangle2D.Float(s * (0.24f + c * 0.22f), s * (0.55f + r * 0.18f), d, d));
            }
        };
    }

    static Icon warning(int size, Color color) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float s = size;
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.5f, s * 0.1f);
                p.lineTo(s * 0.94f, s * 0.88f);
                p.lineTo(s * 0.06f, s * 0.88f);
                p.closePath();
                g.setStroke(stroke(Math.max(1.4f, s / 10f)));
                g.draw(p);
                g.draw(new java.awt.geom.Line2D.Float(s * 0.5f, s * 0.38f, s * 0.5f, s * 0.62f));
                g.fill(new java.awt.geom.Ellipse2D.Float(s * 0.5f - s * 0.05f, s * 0.7f, s * 0.1f, s * 0.1f));
            }
        };
    }

    static Icon check(int size, Color color) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float s = size;
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.15f, s * 0.55f);
                p.lineTo(s * 0.4f, s * 0.78f);
                p.lineTo(s * 0.86f, s * 0.25f);
                g.setStroke(stroke(Math.max(1.8f, s / 7f)));
                g.draw(p);
            }
        };
    }

    static Icon diamond(int size, Color color) {
        return new Drawn(size, color) {
            void draw(Graphics2D g) {
                float s = size;
                Path2D p = new Path2D.Float();
                p.moveTo(s * 0.5f, s * 0.05f);
                p.lineTo(s * 0.95f, s * 0.5f);
                p.lineTo(s * 0.5f, s * 0.95f);
                p.lineTo(s * 0.05f, s * 0.5f);
                p.closePath();
                g.fill(p);
            }
        };
    }
}
