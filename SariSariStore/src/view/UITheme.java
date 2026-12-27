package view;

import java.awt.*;
import java.awt.geom.*;
import java.util.Collections;
import javax.swing.*;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.*;

/** Colors, fonts and component styles used by every screen. */
public class UITheme {
    public static final Color NAVY = new Color(0x1E293B), BLUE = new Color(0x2563EB),
            BG = new Color(0xF8FAFC), TEXT = new Color(0x1F2937), MUTED = new Color(0x64748B),
            GREEN = new Color(0x16A34A), ORANGE = new Color(0xF59E0B), RED = new Color(0xDC2626),
            LINE = new Color(0xE2E8F0), STRIPE = new Color(0xF1F5F9);

    public static Font font(int style, int size) { return new Font("Segoe UI", style, size); }

    public static void install() {
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (key.toString().endsWith(".font")) UIManager.put(key, new FontUIResource(font(Font.PLAIN, 13)));
        }
        for (String k : new String[]{"Panel", "OptionPane", "TabbedPane", "Viewport"})
            UIManager.put(k + ".background", BG);
        var field = new BorderUIResource(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCBD5E1)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        for (String k : new String[]{"TextField", "PasswordField", "FormattedTextField"})
            UIManager.put(k + ".border", field);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.background", Color.WHITE);
        UIManager.put("Button.gradient", null);
        UIManager.put("TabbedPane.selected", Color.WHITE);
    }

    /** Rounded button; the color follows what the button does. */
    public static JButton button(String text) {
        Color color = text.startsWith("Delete") || text.startsWith("Remove") ? RED
                : text.startsWith("Complete") ? GREEN
                : text.matches("Search|Print|Export CSV|View Details") ? MUTED : BLUE;
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(getModel().isRollover() || hasFocus() ? color.darker() : color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setForeground(Color.WHITE);
        b.setFont(font(Font.BOLD, 13));
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g2;
    }

    /** White rounded panel. */
    public static JPanel card() {
        JPanel p = new JPanel(new BorderLayout(10, 6)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        return p;
    }

    /** Row of summary cards; each value label is filled in by the screen. */
    public static JPanel stats(String[] titles, JLabel[] values) {
        JPanel row = new JPanel(new GridLayout(1, 0, 10, 0));
        for (int i = 0; i < titles.length; i++) {
            JPanel c = card();
            JLabel title = new JLabel(titles[i]);
            title.setForeground(MUTED);
            values[i] = new JLabel("0");
            values[i].setFont(font(Font.BOLD, 22));
            c.add(title, BorderLayout.NORTH);
            c.add(values[i]);
            row.add(c);
        }
        return row;
    }

    /** Striped table with colored status cells and an empty message. */
    public static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (isRowSelected(row)) return c;
                c.setBackground(row % 2 == 0 ? Color.WHITE : STRIPE);
                c.setForeground(TEXT);
                Color status = switch (String.valueOf(getValueAt(row, col))) {
                    case "NORMAL", "In Stock" -> GREEN;
                    case "EXPIRING SOON" -> new Color(0xFACC15);
                    case "Low Stock" -> ORANGE;
                    case "EXPIRES TODAY" -> RED;
                    case "Out of Stock" -> RED;
                    case "EXPIRED" -> new Color(0x7F1D1D);
                    default -> null;
                };
                if (status != null) {
                    c.setBackground(status);
                    c.setForeground(status.equals(ORANGE) || status.equals(new Color(0xFACC15))
                            ? TEXT : Color.WHITE);
                    c.setFont(font(Font.BOLD, 12));
                }
                return c;
            }

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    g.setColor(MUTED);
                    g.drawString("No records to show.", 12, 24);
                }
            }
        };
        t.setRowHeight(30);
        t.setFillsViewportHeight(true);
        t.setShowVerticalLines(false);
        t.setGridColor(LINE);
        t.setSelectionBackground(new Color(0xBFDBFE));
        t.setSelectionForeground(TEXT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(font(Font.BOLD, 13));
        t.getTableHeader().setBackground(LINE);
        t.getTableHeader().setPreferredSize(new Dimension(0, 32));
        return t;
    }

    /** Simple drawn icons, so no image files are needed. */
    public static Icon icon(int type, Color color) {
        return new Icon() {
            public int getIconWidth() { return 18; }
            public int getIconHeight() { return 18; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.translate(x, y);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f));
                Shape[] shapes = switch (type) {
                    case 0 -> new Shape[]{rect(2, 2, 5, 5), rect(11, 2, 5, 5), rect(2, 11, 5, 5), rect(11, 11, 5, 5)}; // dashboard
                    case 1 -> new Shape[]{rect(2, 5, 14, 11), line(2, 5, 9, 1), line(9, 1, 16, 5)}; // product
                    case 2 -> new Shape[]{rect(2, 2, 14, 14), line(2, 9, 16, 9)}; // inventory
                    case 3 -> new Shape[]{line(1, 2, 4, 2), line(4, 2, 6, 12), line(6, 12, 15, 12), line(5, 5, 16, 5), line(16, 5, 15, 12)}; // cart
                    case 4 -> new Shape[]{new Ellipse2D.Float(2, 2, 14, 14), line(9, 5, 9, 9), line(9, 9, 12, 11)}; // clock
                    case 5 -> new Shape[]{rect(3, 1, 12, 16), line(6, 6, 12, 6), line(6, 10, 12, 10)}; // receipt
                    case 6 -> new Shape[]{line(2, 16, 16, 16), line(4, 16, 4, 9), line(9, 16, 9, 3), line(14, 16, 14, 7)}; // chart
                    default -> new Shape[]{rect(2, 2, 8, 14), line(7, 9, 17, 9), line(14, 6, 17, 9), line(14, 12, 17, 9)}; // logout
                };
                for (Shape s : shapes) g2.draw(s);
                g2.dispose();
            }
        };
    }

    private static Shape rect(int x, int y, int w, int h) { return new RoundRectangle2D.Float(x, y, w, h, 3, 3); }
    private static Shape line(int a, int b, int c, int d) { return new Line2D.Float(a, b, c, d); }
}
