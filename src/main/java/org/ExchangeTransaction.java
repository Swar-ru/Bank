package org;

public class ExchangeTransaction extends Transaction {
    private final int clientId;
    private final String fromCurrency;
    private final String toCurrency;
    private final double amount;
    private double exchangeRate;
    private double convertedAmount;

    public ExchangeTransaction(int clientId, String fromCurrency, String toCurrency, double amount) {
        super("EXCHANGE");
        this.clientId = clientId;
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.amount = amount;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.processExchange(clientId, fromCurrency, toCurrency, amount, this);
        markCompleted();
    }

    @Override
    public void rollback(Bank bank) throws Exception {
        bank.rollbackExchange(clientId, fromCurrency, toCurrency, amount, convertedAmount);
        markRolledBack();
    }

    public void setExchangeResult(double exchangeRate, double convertedAmount) {
        this.exchangeRate = exchangeRate;
        this.convertedAmount = convertedAmount;
    }

    @Override
    public String toString() {
        if (completed) {
            return String.format("ExchangeTransaction{id=%d, client=%d, %s->%s, amount=%.2f->%.2f, rate=%.4f}",
                    transactionId, clientId, fromCurrency, toCurrency, amount, convertedAmount, exchangeRate);
        }
        return String.format("ExchangeTransaction{id=%d, client=%d, %s->%s, amount=%.2f}",
                transactionId, clientId, fromCurrency, toCurrency, amount);
    }
}
