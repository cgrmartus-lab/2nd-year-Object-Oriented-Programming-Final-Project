package view;

import controller.SalesController;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.table.TableModel;

public class Reports extends JPanel {
    private static final String[] NAMES = {"Daily Sales", "Monthly Sales", "Inventory",
            "Low Stock", "Expiring Products", "Expired Products"};
    private final SalesController controller = new SalesController();
    private final JTextField from = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 9);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 9);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTable[] tables = new JTable[NAMES.length];
    private final JLabel[] stats = new JLabel[3];

    public Reports() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JButton generate = Dashboard.button("Generate");
        JButton export = Dashboard.button("Export CSV");
        JButton print = Dashboard.button("Print");

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (Component c : new Component[]{new JLabel("Sales from:"), from, new JLabel("to:"), to,
                generate, export, print}) top.add(c);
        for (int i = 0; i < NAMES.length; i++) {
            tables[i] = Dashboard.table(Dashboard.model(), 0);
            tabs.addTab(NAMES[i], new JScrollPane(tables[i]));
        }
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(UITheme.stats(new String[]{"Report", "Records", "Total sales (PHP)"}, stats));
        header.add(top, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        add(tabs);

        generate.addActionListener(e -> generate());
        tabs.addChangeListener(e -> generate());
        export.addActionListener(e -> export());
        print.addActionListener(e -> print());
    }

    public void generate() {
        int i = tabs.getSelectedIndex();
        try {
            var data = controller.report(i, from.getText(), to.getText());
            tables[i].setModel(SalesManagement.toModel(data));
            stats[0].setText(NAMES[i]);
            stats[1].setText(String.valueOf(data.rows().size()));
            stats[2].setText(i > 1 ? "-" : String.format("%.2f",
                    data.rows().stream().mapToDouble(r -> Double.parseDouble(r[2].toString())).sum()));
        } catch (IllegalArgumentException e) {
            message(e.getMessage());
        } catch (SQLException e) {
            message("Database error: " + e.getMessage());
        }
    }

    private void export() {
        int i = tabs.getSelectedIndex();
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(NAMES[i].replace(' ', '_') + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        TableModel model = tables[i].getModel();
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(
                chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8))) {
            for (int row = -1; row < model.getRowCount(); row++) { // -1 = header
                StringBuilder line = new StringBuilder();
                for (int col = 0; col < model.getColumnCount(); col++) {
                    Object v = row < 0 ? model.getColumnName(col) : model.getValueAt(row, col);
                    if (col > 0) line.append(',');
                    line.append('"').append(String.valueOf(v).replace("\"", "\"\"")).append('"');
                }
                out.println(line);
            }
            message(out.checkError() ? "Could not save the file." : "Report exported.");
        } catch (IOException e) {
            message("Could not save the file: " + e.getMessage());
        }
    }

    private void print() {
        int i = tabs.getSelectedIndex();
        try {
            tables[i].print(JTable.PrintMode.FIT_WIDTH,
                    new MessageFormat(NAMES[i] + " Report"), new MessageFormat("Page {0}"));
        } catch (PrinterException e) {
            message("Printing failed: " + e.getMessage());
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
