package org;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Client {
    private final int id;
    private final ConcurrentHashMap<String, Double> accounts = new ConcurrentHashMap<>();
    private final String mainCurrency;

    public Client(int id, double balance, String currency) {
        this.id = id;
        this.mainCurrency = currency;
        this.accounts.put(currency, balance);
    }

    public synchronized void deposit(String currency, double amount) {
        accounts.put(currency, accounts.getOrDefault(currency, 0.0) + amount);
    }

    public synchronized void withdraw(String currency, double amount) throws InsufficientFundsException {
        double currentBalance = accounts.getOrDefault(currency, 0.0);
        if (currentBalance < amount) {
            throw new InsufficientFundsException(
                    String.format("Недостаточно средств у клиента %d: требуется %.2f %s, доступно %.2f %s",
                            id, amount, currency, currentBalance, currency));
        }
        accounts.put(currency, currentBalance - amount);
    }

    public synchronized double getBalance(String currency) {
        return accounts.getOrDefault(currency, 0.0);
    }

    public synchronized Map<String, Double> getAllBalances() {
        return new HashMap<>(accounts);
    }

    public String getMainCurrency() {
        return mainCurrency;
    }

    public int getId() {
        return id;
    }

    public synchronized boolean hasCurrency(String currency) {
        return accounts.containsKey(currency) && accounts.get(currency) > 0;
    }

    @Override
    public String toString() {
        return String.format("Client{id=%d, balances=%s}", id, accounts);
    }
}

