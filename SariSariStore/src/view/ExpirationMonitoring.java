package view;

import controller.InventoryController;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;

public class ExpirationMonitoring extends JPanel {
    private final InventoryController controller = new InventoryController();
    private final DefaultTableModel model = Dashboard.model(
            "Product", "Batch ID", "Quantity", "Expiration Date", "Days Left", "Status");
    private final JTable table = Dashboard.table(model, 5);
    private final JLabel notice = new JLabel();
    private List<ProductBatch> shown = new ArrayList<>();

    public ExpirationMonitoring() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JButton change = Dashboard.button("Change Expiry Date");
        JButton remove = Dashboard.button("Remove Expired Batch");
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(change);
        bottom.add(remove);

        add(notice, BorderLayout.NORTH);
        add(new JScrollPane(table));
        add(bottom, BorderLayout.SOUTH);

        change.addActionListener(e -> changeDate());
        remove.addActionListener(e -> removeBatch());
    }

    public void refresh() {
        try {
            shown = controller.getBatches();
            Map<Integer, String> names = new HashMap<>();
            for (Product p : controller.getProducts()) names.put(p.getProductID(), p.getProductName());

            model.setRowCount(0);
            int expired = 0, soon = 0;
            for (ProductBatch b : shown) {
                String status = b.getExpirationStatus();
                if (status.equals("EXPIRED")) expired++;
                else if (!status.equals("NORMAL")) soon++;
                Object date = b.getExpirationDate() == null ? "-" : b.getExpirationDate();
                Object days = b.getDaysRemaining() == null ? "-" : b.getDaysRemaining();
                model.addRow(new Object[]{names.get(b.getProductId()), b.getBatchId(),
                        b.getQuantity(), date, days, status});
            }
            notice.setText(expired + " expired batch(es), " + soon + " expiring within 7 days.");
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private ProductBatch selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            message("Select a batch first.");
            return null;
        }
        return shown.get(row);
    }

    private void changeDate() {
        ProductBatch b = selected();
        if (b == null) return;
        String current = b.getExpirationDate() == null ? "" : b.getExpirationDate().toString();
        String text = JOptionPane.showInputDialog(this,
                "New expiry date (YYYY-MM-DD, blank for none):", current);
        if (text == null) return;
        try {
            controller.updateExpiry(b.getBatchId(), text);
            message("Expiry date updated.");
            refresh();
        } catch (IllegalArgumentException e) {
            message(e.getMessage());
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void removeBatch() {
        ProductBatch b = selected();
        if (b == null || JOptionPane.showConfirmDialog(this, "Remove batch " + b.getBatchId() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            message(controller.removeExpired(b.getBatchId())
                    ? "Expired batch removed." : "Only expired batches can be removed.");
            refresh();
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
