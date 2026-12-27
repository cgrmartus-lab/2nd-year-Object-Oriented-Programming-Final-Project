package view;

import controller.InventoryController;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;

public class InventoryManagement extends JPanel {
    private final InventoryController controller = new InventoryController();
    private final DefaultTableModel model = Dashboard.model(
            "ID", "Name", "Available", "Minimum", "Nearest Expiry", "Status");
    private final JTable table = Dashboard.table(model, 5);
    private final JLabel notice = new JLabel();
    private List<Product> shown = new ArrayList<>();
    private final JTextField searchBox = new JTextField(14);
    private final JComboBox<String> filter = new JComboBox<>(
            new String[]{"All statuses", "In Stock", "Low Stock", "Out of Stock"});
    private final JLabel[] stats = new JLabel[4];

    public InventoryManagement() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JButton restock = Dashboard.button("Restock");
        JButton minimum = Dashboard.button("Set Minimum Stock");
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(restock);
        bottom.add(minimum);

        JButton search = Dashboard.button("Search");
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tools.add(new JLabel("Name:"));
        tools.add(searchBox);
        tools.add(search);
        tools.add(filter);
        tools.add(notice);
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UITheme.stats(new String[]{"Products", "Units available", "Low stock", "Out of stock"}, stats));
        top.add(tools, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        search.addActionListener(e -> refresh());
        searchBox.addActionListener(e -> refresh());
        filter.addActionListener(e -> refresh());
        add(new JScrollPane(table));
        add(bottom, BorderLayout.SOUTH);

        restock.addActionListener(e -> restock());
        minimum.addActionListener(e -> setMinimum());
    }

    public void refresh() {
        try {
            Map<Integer, LocalDate> nearest = new HashMap<>();
            for (ProductBatch b : controller.getBatches()) { // already sorted by expiry
                if (b.isSellable() && b.getExpirationDate() != null)
                    nearest.putIfAbsent(b.getProductId(), b.getExpirationDate());
            }
            List<Product> all = controller.getProducts();
            stats[0].setText(String.valueOf(all.size()));
            stats[1].setText(String.valueOf(all.stream().mapToInt(Product::getStockQuantity).sum()));
            stats[2].setText(String.valueOf(all.stream().filter(p -> p.getStatus().equals("Low Stock")).count()));
            stats[3].setText(String.valueOf(all.stream().filter(p -> p.getStatus().equals("Out of Stock")).count()));
            String word = searchBox.getText().trim().toLowerCase();
            shown = all.stream()
                    .filter(p -> p.getProductName().toLowerCase().contains(word))
                    .filter(p -> filter.getSelectedIndex() == 0 || p.getStatus().equals(filter.getSelectedItem()))
                    .toList();
            model.setRowCount(0);
            for (Product p : shown) {
                LocalDate date = nearest.get(p.getProductID());
                model.addRow(new Object[]{p.getProductID(), p.getProductName(), p.getStockQuantity(),
                        p.getMinimumStock(), date == null ? "-" : date, p.getStatus()});
            }
            notice.setText("Showing " + shown.size() + " of " + all.size());
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private Product selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            message("Select a product first.");
            return null;
        }
        return shown.get(row);
    }

    private void restock() {
        Product p = selected();
        if (p == null) return;
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
        JTextField expiry = new JTextField();
        Object[] form = {"Quantity to add:", quantity, "Expiry (YYYY-MM-DD, optional):", expiry};
        while (JOptionPane.showConfirmDialog(this, form, "Restock " + p.getProductName(),
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                controller.restock(p.getProductID(), (Integer) quantity.getValue(), expiry.getText());
                message("Stock added.");
                refresh();
                return;
            } catch (IllegalArgumentException e) {
                message(e.getMessage());
            } catch (SQLException e) {
                message("Database error: " + e.getMessage());
            }
        }
    }

    private void setMinimum() {
        Product p = selected();
        if (p == null) return;
        JSpinner value = new JSpinner(new SpinnerNumberModel(p.getMinimumStock(), 0, 100000, 1));
        if (JOptionPane.showConfirmDialog(this, value, "Minimum stock",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            controller.setMinimum(p, (Integer) value.getValue());
            message("Minimum stock saved.");
            refresh();
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
