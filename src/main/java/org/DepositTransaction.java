package org;

public class DepositTransaction extends Transaction{
    private final int clientId;
    private final double amount;
    private String currency;

    public DepositTransaction(int clientId, double amount) {
        super("DEPOSIT");
        this.clientId = clientId;
        this.amount = amount;
    }

    public DepositTransaction(int clientId, double amount, String currency) {
        super("DEPOSIT");
        this.clientId = clientId;
        this.amount = amount;
        this.currency = currency;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.processDeposit(clientId, amount, currency);
        markCompleted();
    }

    @Override
    public void rollback(Bank bank) throws Exception {
        bank.processWithdraw(clientId, amount, currency);
        markRolledBack();
    }

    @Override
    public String toString() {
        return String.format("DepositTransaction{id=%d, client=%d, amount=%.2f, currency=%s}",
                transactionId, clientId, amount, currency != null ? currency : "main");
    }
}
