import javax.swing.CellRendererPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

class FrozenColumnTable extends JTable {
    static final int MIN_SCROLL_AREA = 200;

    private final int frozenColumns;
    private final CellRendererPane stickyPane = new CellRendererPane();
    private boolean paintingNatural;

    FrozenColumnTable(TableModel model, int frozenColumns) {
        super(model);
        this.frozenColumns = frozenColumns;
        getSelectionModel().addListSelectionListener(e -> repaint());
        getColumnModel().getSelectionModel().addListSelectionListener(e -> repaint());
    }

    static boolean canFreeze(int frozenWidth, int viewWidth) {
        return frozenWidth > 0 && viewWidth - frozenWidth >= MIN_SCROLL_AREA;
    }

    int frozenWidth() {
        int w = 0;
        int n = Math.min(frozenColumns, getColumnModel().getColumnCount());
        for (int i = 0; i < n; i++) w += getColumnModel().getColumn(i).getWidth();
        return w;
    }

    private JViewport viewport() {
        return getParent() instanceof JViewport ? (JViewport) getParent() : null;
    }

    private int scrollX() {
        JViewport vp = viewport();
        return vp == null ? 0 : vp.getViewPosition().x;
    }

    boolean stickyActive() {
        JViewport vp = viewport();
        return vp != null && canFreeze(frozenWidth(), vp.getWidth());
    }

    @Override public Rectangle getCellRect(int row, int column, boolean includeSpacing) {
        Rectangle r = super.getCellRect(row, column, includeSpacing);
        if (!paintingNatural && column >= 0 && column < frozenColumns && stickyActive()) r.x += scrollX();
        return r;
    }

    @Override public int columnAtPoint(Point p) {
        if (!paintingNatural && stickyActive()) {
            int sx = scrollX();
            if (p.x >= sx && p.x < sx + frozenWidth()) return super.columnAtPoint(new Point(p.x - sx, p.y));
        }
        return super.columnAtPoint(p);
    }

    private boolean isFrozenRect(Rectangle r, int sx) {
        int n = Math.min(frozenColumns, getColumnModel().getColumnCount());
        for (int c = 0; c < n; c++) {
            Rectangle natural = super.getCellRect(0, c, false);
            if (r.x == sx + natural.x && r.width == natural.width) return true;
        }
        return false;
    }

    @Override public void scrollRectToVisible(Rectangle r) {
        if (!paintingNatural && stickyActive()) {
            int sx = scrollX(), fw = frozenWidth();
            if (!isFrozenRect(r, sx)) r = new Rectangle(r.x - fw, r.y, r.width + fw, r.height);
        }
        super.scrollRectToVisible(r);
    }

    @Override protected void paintComponent(Graphics g) {
        paintingNatural = true;
        try {
            super.paintComponent(g);
        } finally {
            paintingNatural = false;
        }
        if (stickyActive()) paintFrozen(g);
    }

    private void paintFrozen(Graphics g) {
        int sx = scrollX(), fw = frozenWidth();
        Rectangle clip = g.getClipBounds();
        if (clip == null) clip = getVisibleRect();
        Rectangle area = clip.intersection(new Rectangle(sx, 0, fw, getHeight()));
        if (!area.isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.clipRect(area.x, area.y, area.width, area.height);
            g2.setColor(getBackground());
            g2.fillRect(area.x, area.y, area.width, area.height);
            int rMin = rowAtPoint(new Point(sx, area.y));
            int rMax = rowAtPoint(new Point(sx, area.y + area.height - 1));
            if (rMin < 0) rMin = 0;
            if (rMax < 0) rMax = getRowCount() - 1;
            int n = Math.min(frozenColumns, getColumnCount());
            for (int row = rMin; row <= rMax; row++) {
                for (int col = 0; col < n; col++) {
                    if (isEditing() && row == getEditingRow() && col == getEditingColumn()) continue;
                    Rectangle r = getCellRect(row, col, false);
                    if (r.width <= 0) continue;
                    Component c = prepareRenderer(getCellRenderer(row, col), row, col);
                    stickyPane.paintComponent(g2, c, this, r.x, r.y, r.width, r.height, true);
                }
            }
            g2.dispose();
        }
        if (sx > 0) {
            Graphics2D g3 = (Graphics2D) g.create();
            g3.clipRect(clip.x, clip.y, clip.width, clip.height);
            for (int i = 0; i < 4; i++) {
                g3.setColor(new Color(0, 0, 0, 38 - i * 9));
                g3.fillRect(sx + fw + i, clip.y, 1, clip.height);
            }
            g3.dispose();
        }
    }
}
