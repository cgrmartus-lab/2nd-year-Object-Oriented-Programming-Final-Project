package view;

import controller.ProductController;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;

public class ProductManagement extends JPanel {
    private final ProductController controller = new ProductController();
    private final JTextField searchBox = new JTextField(20);
    private List<Product> shown = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(new String[]
            {"ID", "Name", "Category", "Price", "Stock", "Minimum", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = Dashboard.table(model, 6);

    public ProductManagement() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton search = Dashboard.button("Search");
        top.add(new JLabel("Name or ID:"));
        top.add(searchBox);
        top.add(search);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton add = Dashboard.button("Add");
        JButton edit = Dashboard.button("Edit");
        JButton delete = Dashboard.button("Delete");
        bottom.add(add);
        bottom.add(edit);
        bottom.add(delete);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table));
        add(bottom, BorderLayout.SOUTH);

        search.addActionListener(e -> refresh());
        searchBox.addActionListener(e -> refresh());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            Product p = selected();
            if (p != null) openForm(p);
        });
        delete.addActionListener(e -> deleteSelected());
    }

    public void refresh() {
        try {
            shown = controller.search(searchBox.getText());
            model.setRowCount(0);
            for (Product p : shown) {
                model.addRow(new Object[]{p.getProductID(), p.getProductName(), p.getCategory(),
                        String.format("%.2f", p.getPrice()), p.getStockQuantity(),
                        p.getMinimumStock(), p.getStatus()});
            }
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

    // p == null means a new product
    private void openForm(Product p) {
        JTextField id = new JTextField(), name = new JTextField(), price = new JTextField();
        JTextField detail = new JTextField(), expiry = new JTextField();
        JComboBox<String> category = new JComboBox<>(
                new String[]{"Food", "Beverages", "Household Items"});
        JSpinner stock = new JSpinner(new SpinnerNumberModel(0, 0, 100000, 1));
        JSpinner minimum = new JSpinner(new SpinnerNumberModel(5, 0, 100000, 1));

        if (p != null) {
            id.setText(String.valueOf(p.getProductID()));
            id.setEditable(false);
            name.setText(p.getProductName());
            price.setText(String.valueOf(p.getPrice()));
            category.setSelectedItem(p.getCategory());
            stock.setValue(p.getStockQuantity());
            minimum.setValue(p.getMinimumStock());
            if (p instanceof BeverageProduct b) detail.setText(b.getVolume());
            if (p instanceof HouseholdProduct h) detail.setText(h.getHouseholdType());
            stock.setEnabled(false);  // changed by restocking (next step)
            expiry.setEnabled(false);
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        Object[][] fields = {{"Product ID", id}, {"Name", name}, {"Category", category},
                {"Selling price", price}, {"Initial stock", stock}, {"Minimum stock", minimum},
                {"Size / household type", detail}, {"Expiry (YYYY-MM-DD)", expiry}};
        for (Object[] f : fields) {
            form.add(new JLabel((String) f[0]));
            form.add((Component) f[1]);
        }

        // Reopen the form after an error so typed values are not lost
        while (JOptionPane.showConfirmDialog(this, form, p == null ? "Add Product" : "Edit Product",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                controller.save(p == null, id.getText(), name.getText(),
                        (String) category.getSelectedItem(), price.getText(),
                        (Integer) stock.getValue(), (Integer) minimum.getValue(),
                        detail.getText(), expiry.getText());
                message("Product saved.");
                refresh();
                return;
            } catch (IllegalArgumentException e) {
                message(e.getMessage());
            } catch (SQLException e) {
                message("Database error: " + e.getMessage());
            }
        }
    }

    private void deleteSelected() {
        Product p = selected();
        if (p == null || JOptionPane.showConfirmDialog(this, "Delete " + p.getProductName() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            controller.delete(p.getProductID());
            message("Product deleted.");
            refresh();
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
