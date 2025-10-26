package org;

public class TransferTransaction extends Transaction {
    private final int senderId;
    private final int receiverId;
    private final double amount;
    private String senderCurrency;
    private String receiverCurrency;
    private double exchangeRate;
    private double convertedAmount;

    public TransferTransaction(int senderId, int receiverId, double amount) {
        super("TRANSFER");
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.amount = amount;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.processTransfer(senderId, receiverId, amount, this);
        markCompleted();
    }

    @Override
    public void rollback(Bank bank) throws Exception {
        bank.rollbackTransfer(senderId, receiverId, amount, senderCurrency, receiverCurrency, convertedAmount);
        markRolledBack();
    }

    public void setCurrencyInfo(String senderCurrency, String receiverCurrency, double exchangeRate, double convertedAmount) {
        this.senderCurrency = senderCurrency;
        this.receiverCurrency = receiverCurrency;
        this.exchangeRate = exchangeRate;
        this.convertedAmount = convertedAmount;
    }

    @Override
    public String toString() {
        if (completed && senderCurrency != null && receiverCurrency != null) {
            return String.format("TransferTransaction{id=%d, from=%d(%s), to=%d(%s), amount=%.2f->%.2f, rate=%.4f}",
                    transactionId, senderId, senderCurrency, receiverId, receiverCurrency,
                    amount, convertedAmount, exchangeRate);
        }
        return String.format("TransferTransaction{id=%d, from=%d, to=%d, amount=%.2f}",
                transactionId, senderId, receiverId, amount);
    }
}
