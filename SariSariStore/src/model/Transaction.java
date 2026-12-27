package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Transaction {
    private int transactionId;
    private final LocalDateTime date;
    private final List<TransactionItem> items = new ArrayList<>();
    private double totalAmount;
    private double amountPaid;
    private double changeAmount;

    // New sale
    public Transaction() { this.date = LocalDateTime.now(); }

    // Saved sale loaded from the database
    public Transaction(int id, LocalDateTime date, double total, double paid, double change) {
        this.transactionId = id;
        this.date = date;
        this.totalAmount = total;
        this.amountPaid = paid;
        this.changeAmount = change;
    }

    public void addItem(TransactionItem item) {
        items.add(item);
        totalAmount = Math.round((totalAmount + item.getSubtotal()) * 100) / 100.0;
    }

    public void pay(double amount) {
        if (!Double.isFinite(amount) || amount < totalAmount)
            throw new IllegalArgumentException("Insufficient payment.");
        amountPaid = amount;
        changeAmount = Math.round((amount - totalAmount) * 100) / 100.0;
    }

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int id) { this.transactionId = id; }
    public LocalDateTime getDate() { return date; }
    public List<TransactionItem> getItems() { return Collections.unmodifiableList(items); }
    public double getTotalAmount() { return totalAmount; }
    public double getAmountPaid() { return amountPaid; }
    public double getChangeAmount() { return changeAmount; }
}
