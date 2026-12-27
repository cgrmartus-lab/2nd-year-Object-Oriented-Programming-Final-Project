package view;

import controller.SalesController;
import dao.ReportDAO;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class SalesManagement extends JPanel {
    private final SalesController controller = new SalesController();
    private final JTextField searchBox = new JTextField(18);
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private final JLabel[] stats = new JLabel[4];
    private final JTable table = Dashboard.table(Dashboard.model("ID"), 0);

    public SalesManagement() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JButton search = Dashboard.button("Search");
        JButton view = Dashboard.button("View Details");

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("ID, date or product:"));
        top.add(searchBox);
        top.add(search);
        top.add(new JLabel("From:"));
        top.add(from);
        top.add(new JLabel("To:"));
        top.add(to);
        top.add(view);
        from.setToolTipText("YYYY-MM-DD, blank for any date");
        to.setToolTipText("YYYY-MM-DD, blank for any date");
        from.addActionListener(e -> refresh());
        to.addActionListener(e -> refresh());
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(UITheme.stats(new String[]{"Sales today (PHP)", "Sales this month (PHP)",
                "Transactions shown", "Total shown (PHP)"}, stats));
        header.add(top, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        add(new JScrollPane(table));

        search.addActionListener(e -> refresh());
        searchBox.addActionListener(e -> refresh());
        view.addActionListener(e -> showDetails());
    }

    static DefaultTableModel toModel(ReportDAO.Table data) {
        DefaultTableModel model = Dashboard.model(data.columns());
        data.rows().forEach(model::addRow);
        return model;
    }

    public void refresh() {
        try {
            LocalDate start = from.getText().isBlank() ? LocalDate.MIN : LocalDate.parse(from.getText().trim());
            LocalDate end = to.getText().isBlank() ? LocalDate.MAX : LocalDate.parse(to.getText().trim());
            ReportDAO.Table all = controller.history(searchBox.getText());
            var rows = all.rows().stream().filter(r -> {
                LocalDate day = LocalDate.parse(r[1].toString().substring(0, 10));
                return !day.isBefore(start) && !day.isAfter(end);
            }).toList();
            table.setModel(toModel(new ReportDAO.Table(all.columns(), rows)));
            stats[2].setText(String.valueOf(rows.size()));
            stats[3].setText(String.format("%.2f",
                    rows.stream().mapToDouble(r -> Double.parseDouble(r[4].toString())).sum()));
            String today = LocalDate.now().toString();
            stats[0].setText(total(0, today).toString());
            stats[1].setText(total(1, LocalDate.now().withDayOfMonth(1).toString()).toString());
        } catch (java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-12-31.");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    private Object total(int type, String from) throws SQLException {
        var rows = controller.report(type, from, LocalDate.now().toString()).rows();
        return rows.isEmpty() ? "0.00" : rows.get(0)[2];
    }

    private void showDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a transaction first.");
            return;
        }
        int id = ((Number) table.getValueAt(row, 0)).intValue();
        try {
            JScrollPane pane = new JScrollPane(Dashboard.table(toModel(controller.details(id)), 0));
            pane.setPreferredSize(new Dimension(520, 220));
            JOptionPane.showMessageDialog(this, pane, "Transaction #" + id, JOptionPane.PLAIN_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }
}
