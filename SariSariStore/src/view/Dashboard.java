package view;

import dao.ProductBatchDAO;
import dao.ReportDAO;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import controller.InventoryController;
import controller.SalesController;
import model.Product;
import model.ProductBatch;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

public class Dashboard extends JFrame {
    private final CardLayout layout = new CardLayout();
    private final JPanel pages = new JPanel(layout);
    private final JPanel cards = new JPanel(new GridLayout(2, 3, 14, 14));
    private final ProductManagement products = new ProductManagement();

    private final InventoryManagement inventory = new InventoryManagement();
    private final ExpirationMonitoring expiry = new ExpirationMonitoring();
    private final JLabel warning = new JLabel();
    private final POS pos = new POS();
    private final SalesManagement sales = new SalesManagement();
    private final Reports reports = new Reports();

    private final DefaultTableModel recent = model("ID", "Date", "Products", "Total (PHP)");
    private final DefaultTableModel low = model("Product", "Available", "Status");
    private final DefaultTableModel expiring = model("Product", "Qty", "Expires", "Status");
    private final List<JToggleButton> nav = new ArrayList<>();
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));

    public Dashboard() {
        super("Sari-Sari Store Management System");
        cards.setOpaque(false);
        warning.setForeground(UITheme.MUTED);

        JPanel sections = new JPanel(new GridLayout(2, 1, 0, 14));
        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
        lower.add(section("Low-stock products", low));
        lower.add(section("Expiration warnings", expiring));
        sections.add(section("Recent transactions", recent));
        sections.add(lower);
        sections.setPreferredSize(new Dimension(600, 380));

        JPanel homePage = new JPanel(new BorderLayout(0, 14));
        homePage.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
        JPanel summary = new JPanel(new BorderLayout(0, 8));
        summary.add(cards);
        summary.add(warning, BorderLayout.SOUTH);
        homePage.add(summary, BorderLayout.NORTH);
        homePage.add(sections);

        menu.setOpaque(false);
        page("home", "Dashboard", 0, new JScrollPane(homePage), this::refreshStats);
        page("products", "Product Management", 1, products, products::refresh);
        page("inventory", "Inventory Management", 2, inventory, inventory::refresh);
        page("pos", "Point of Sale", 3, pos, pos::refresh);
        page("expiry", "Expiration Monitoring", 4, expiry, expiry::refresh);
        page("sales", "Sales and Transactions", 5, sales, sales::refresh);
        page("reports", "Reports", 6, reports, reports::generate);
        nav.get(0).setSelected(true);

        JLabel brand = new JLabel("Sari-Sari Store", UITheme.icon(1, UITheme.ORANGE), SwingConstants.LEFT);
        brand.setForeground(Color.WHITE);
        brand.setFont(UITheme.font(Font.BOLD, 19));
        brand.setIconTextGap(10);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 10, 18, 0));

        JToggleButton logout = navButton("Logout", 7);
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY);
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 10, 14, 10));
        sidebar.setPreferredSize(new Dimension(230, 0));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(brand, BorderLayout.NORTH);
        top.add(menu);
        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(logout, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);
        add(pages);

        logout.addActionListener(e -> {
            logout.setSelected(false);
            String[] options = {"Log out", "Exit", "Cancel"};
            int choice = JOptionPane.showOptionDialog(this, "What would you like to do?", "Confirm",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[2]);
            if (choice == 1) System.exit(0);
            if (choice == 0) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });

        refreshStats();
        setSize(1200, 760);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    static JButton button(String text) {
        return UITheme.button(text);
    }

    private void page(String key, String title, int icon, JComponent content, Runnable refresh) {
        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.font(Font.BOLD, 22));
        heading.setBorder(BorderFactory.createEmptyBorder(16, 16, 4, 16));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(heading, BorderLayout.NORTH);
        wrapper.add(content);
        pages.add(wrapper, key);

        JToggleButton b = navButton(title, icon);
        nav.add(b);
        menu.add(b);
        b.addActionListener(e -> {
            nav.forEach(other -> other.setSelected(other == b));
            refresh.run();
            layout.show(pages, key);
        });
    }

    private JToggleButton navButton(String text, int icon) {
        JToggleButton b = new JToggleButton(text, UITheme.icon(icon, Color.WHITE)) {
            @Override protected void paintComponent(Graphics g) {
                if (isSelected() || getModel().isRollover()) {
                    Graphics2D g2 = UITheme.smooth(g);
                    g2.setColor(isSelected() ? UITheme.BLUE : new Color(0x334155));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setForeground(Color.WHITE);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIconTextGap(12);
        b.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 8));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel section(String title, DefaultTableModel model) {
        JPanel panel = UITheme.card();
        JLabel label = new JLabel(title);
        label.setFont(UITheme.font(Font.BOLD, 15));
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(UITheme.table(model)));
        return panel;
    }

    // Uses the existing controllers, read only
    private void refreshSections() throws SQLException {
        recent.setRowCount(0);
        new SalesController().history("").rows().stream().limit(5)
                .forEach(r -> recent.addRow(new Object[]{r[0], r[1], r[2], r[4]}));
        InventoryController stock = new InventoryController();
        Map<Integer, String> names = new HashMap<>();
        low.setRowCount(0);
        for (Product p : stock.getProducts()) {
            names.put(p.getProductID(), p.getProductName());
            if (!p.getStatus().equals("In Stock"))
                low.addRow(new Object[]{p.getProductName(), p.getStockQuantity(), p.getStatus()});
        }
        expiring.setRowCount(0);
        for (ProductBatch b : stock.getBatches()) {
            if (!b.getExpirationStatus().equals("NORMAL"))
                expiring.addRow(new Object[]{names.get(b.getProductId()), b.getQuantity(),
                        b.getExpirationDate(), b.getExpirationStatus()});
        }
    }

    private void refreshStats() {
        try {
            new ProductBatchDAO().markExpired();
            ReportDAO.Stats s = new ReportDAO().getDashboardStats();
            cards.removeAll();
            card("Total Products", String.valueOf(s.products()));
            card("Total Inventory", String.valueOf(s.quantity()));
            card("Today's Sales", String.format("PHP %.2f", s.todaySales()));
            card("Low Stock Items", String.valueOf(s.lowStock()));
            card("Expiring Products", String.valueOf(s.expiringSoon()));
            card("Expired Products", String.valueOf(s.expired()));
            warning.setText(s.lowStock() + s.expiringSoon() + s.expired() == 0
                    ? "No stock or expiry warnings."
                    : "Warnings: " + s.lowStock() + " low stock, " + s.expiringSoon()
                            + " expiring soon, " + s.expired() + " expired.");
            refreshSections();
            cards.revalidate();
            cards.repaint();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    private void card(String title, String value) {
        int i = cards.getComponentCount();
        Color accent = new Color[]{UITheme.BLUE, UITheme.NAVY, UITheme.GREEN,
                UITheme.ORANGE, UITheme.ORANGE, UITheme.RED}[i];
        JPanel card = UITheme.card();
        JLabel label = new JLabel(title, UITheme.icon(new int[]{1, 2, 6, 3, 4, 4}[i], accent),
                SwingConstants.LEFT);
        label.setForeground(UITheme.MUTED);
        label.setIconTextGap(8);
        JLabel number = new JLabel(value);
        number.setFont(UITheme.font(Font.BOLD, 28));
        number.setForeground(accent);
        card.add(label, BorderLayout.NORTH);
        card.add(number);
        cards.add(card);
    }

    // Read-only table model shared by the screens
    static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    static JTable table(DefaultTableModel model, int statusColumn) {
        return UITheme.table(model);
    }
}
