package org;

public class WithdrawTransaction extends Transaction{
    private final int clientId;
    private final double amount;
    private String currency;

    public WithdrawTransaction(int clientId, double amount) {
        super("WITHDRAW");
        this.clientId = clientId;
        this.amount = amount;
    }

    public WithdrawTransaction(int clientId, double amount, String currency) {
        super("WITHDRAW");
        this.clientId = clientId;
        this.amount = amount;
        this.currency = currency;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.processWithdraw(clientId, amount, currency);
        markCompleted();
    }

    @Override
    public void rollback(Bank bank) throws Exception {
        bank.processDeposit(clientId, amount, currency);
        markRolledBack();
    }

    @Override
    public String toString() {
        return String.format("WithdrawTransaction{id=%d, client=%d, amount=%.2f, currency=%s}",
                transactionId, clientId, amount, currency != null ? currency : "main");
    }
}
