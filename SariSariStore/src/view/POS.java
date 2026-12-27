package view;

import controller.SalesController;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.*;

public class POS extends JPanel {
    private final SalesController controller = new SalesController();
    private final DefaultTableModel productModel = Dashboard.model(
            "ID", "Name", "Price", "Available", "Status");
    private final DefaultTableModel cartModel = Dashboard.model(
            "Product", "Price", "Qty", "Subtotal");
    private final JTable productTable = Dashboard.table(productModel, 4);
    private final JTable cartTable = Dashboard.table(cartModel, 0);
    private final JTextField searchBox = new JTextField(14);
    private final JTextField payment = new JTextField(8);
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    private final JLabel total = new JLabel();
    private final JLabel change = new JLabel();
    private List<Product> shown = new ArrayList<>();
    private final JComboBox<String> category = new JComboBox<>(
            new String[]{"All categories", "Food", "Beverages", "Household Items"});

    public POS() {
        super(new GridLayout(1, 2, 14, 0));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JButton search = Dashboard.button("Search");
        JButton addButton = Dashboard.button("Add to Cart");
        JButton remove = Dashboard.button("Remove");
        JButton complete = Dashboard.button("Complete Sale");

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.add(row(searchBox, search, category), BorderLayout.NORTH);
        left.add(new JScrollPane(productTable));
        left.add(row(new JLabel("Quantity:"), quantity, addButton), BorderLayout.SOUTH);

        JPanel pay = new JPanel(new GridLayout(0, 1));
        total.setFont(UITheme.font(Font.BOLD, 32));
        total.setForeground(UITheme.BLUE);
        pay.add(total);
        pay.add(row(new JLabel("Payment:"), payment));
        pay.add(change);
        JButton less = Dashboard.button("- 1");
        JButton more = Dashboard.button("+ 1");
        pay.add(row(less, more, remove, complete));
        less.addActionListener(e -> step(-1));
        more.addActionListener(e -> step(1));
        category.addActionListener(e -> refresh());
        productTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) addToCart();
            }
        });

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.add(new JLabel("Shopping Cart"), BorderLayout.NORTH);
        right.add(new JScrollPane(cartTable));
        right.add(pay, BorderLayout.SOUTH);
        add(left);
        add(right);

        search.addActionListener(e -> refresh());
        searchBox.addActionListener(e -> refresh());
        addButton.addActionListener(e -> addToCart());
        remove.addActionListener(e -> removeFromCart());
        complete.addActionListener(e -> completeSale());
        payment.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { showChange(); }
            public void removeUpdate(DocumentEvent e) { showChange(); }
            public void changedUpdate(DocumentEvent e) { showChange(); }
        });
        showCart();
    }

    private JPanel row(JComponent... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent part : parts) panel.add(part);
        return panel;
    }

    public void refresh() {
        try {
            shown = controller.search(searchBox.getText()).stream()
                    .filter(p -> category.getSelectedIndex() == 0
                            || p.getCategory().equals(category.getSelectedItem()))
                    .toList();
            productModel.setRowCount(0);
            for (Product p : shown) {
                productModel.addRow(new Object[]{p.getProductID(), p.getProductName(),
                        money(p.getPrice()), p.getStockQuantity(), p.getStatus()});
            }
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void addToCart() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            message("Select a product first.");
            return;
        }
        try {
            controller.addToCart(shown.get(row), (Integer) quantity.getValue());
            quantity.setValue(1);
            showCart();
        } catch (IllegalArgumentException e) {
            message(e.getMessage());
        }
    }

    private void removeFromCart() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            message("Select a cart item first.");
            return;
        }
        controller.remove(controller.getCart().get(row).product().getProductID());
        showCart();
    }

    // Changes the selected cart quantity by one
    private void step(int change) {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            message("Select a cart item first.");
            return;
        }
        SalesController.CartLine line = controller.getCart().get(row);
        try {
            if (change > 0) {
                controller.addToCart(line.product(), 1);
            } else {
                controller.remove(line.product().getProductID());
                if (line.quantity() > 1) controller.addToCart(line.product(), line.quantity() - 1);
            }
            showCart();
            // a reduced item moves to the bottom of the cart
            int at = change > 0 ? row : cartTable.getRowCount() - 1;
            if (at >= 0) cartTable.setRowSelectionInterval(at, at);
        } catch (IllegalArgumentException e) {
            message(e.getMessage());
        }
    }

    private void showCart() {
        cartModel.setRowCount(0);
        for (SalesController.CartLine line : controller.getCart()) {
            cartModel.addRow(new Object[]{line.product().getProductName(),
                    money(line.product().getPrice()), line.quantity(), money(line.subtotal())});
        }
        total.setText("Total: PHP " + money(controller.getTotal()));
        showChange();
    }

    private void showChange() {
        try {
            double value = Double.parseDouble(payment.getText().trim()) - controller.getTotal();
            change.setText(value < 0 ? "Payment is not enough." : "Change: PHP " + money(value));
        } catch (NumberFormatException e) {
            change.setText("Change: -");
        }
    }

    private void completeSale() {
        try {
            Transaction sale = controller.checkout(payment.getText());
            StringBuilder receipt = new StringBuilder("Transaction #" + sale.getTransactionId() + "\n\n");
            for (TransactionItem item : sale.getItems()) {
                receipt.append(String.format("%s x%d = PHP %.2f (batch %d)%n", item.getProductName(),
                        item.getQuantity(), item.getSubtotal(), item.getBatchId()));
            }
            receipt.append(String.format("%nTotal: PHP %.2f%nPaid: PHP %.2f%nChange: PHP %.2f",
                    sale.getTotalAmount(), sale.getAmountPaid(), sale.getChangeAmount()));
            message(receipt.toString());
            payment.setText("");
            showCart();
            refresh();
        } catch (IllegalArgumentException e) {
            message(e.getMessage());
            refresh();
        } catch (SQLException e) {
            message("Sale not saved. Database error: " + e.getMessage());
        }
    }

    private String money(double value) {
        return String.format("%.2f", value);
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
