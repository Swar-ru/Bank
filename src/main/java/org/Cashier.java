package org;

public class Cashier extends Thread {
    private final int id;
    private final Bank bank;
    private volatile boolean active = true;
    private int processedCount = 0;
    private int failedCount = 0;

    public Cashier(int id, Bank bank) {
        super("Cashier-" + id);
        this.id = id;
        this.bank = bank;
    }

    @Override
    public void run() {
        while (active || !bank.isTransactionQueueEmpty()) {
            try {
                Transaction transaction = bank.getNextTransaction();
                if (transaction != null) {
                    processTransaction(transaction);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        bank.notifyObservers(String.format("Касса %d завершила работу. Обработано: %d, Ошибок: %d",
                id, processedCount, failedCount));
    }

    private void processTransaction(Transaction transaction) {
        try {
            bank.notifyObservers("Касса " + id + " начинает обработку: " + transaction);
            transaction.process(bank);
            processedCount++;
            bank.notifyObservers("Касса " + id + " успешно обработала: " + transaction);
        } catch (Exception e) {
            failedCount++;
            bank.notifyObservers("ОШИБКА в кассе " + id + " при обработке " + transaction +
                    ": " + e.getMessage());

            // Попытка отката транзакции
            try {
                if (!transaction.isCompleted() && !transaction.isRolledBack()) {
                    transaction.rollback(bank);
                    bank.notifyObservers("Транзакция откатана: " + transaction);
                }
            } catch (Exception rollbackException) {
                bank.notifyObservers("КРИТИЧЕСКАЯ ОШИБКА при откате " + transaction +
                        ": " + rollbackException.getMessage());
            }
        }
    }

    public void stopCashier() {
        active = false;
        this.interrupt();
    }

    public int getProcessedCount() {
        return processedCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    // Методы для прямого вызова операций
    public void deposit(int clientId, double amount) {
        bank.submitTransaction(new DepositTransaction(clientId, amount));
    }

    public void deposit(int clientId, double amount, String currency) {
        bank.submitTransaction(new DepositTransaction(clientId, amount, currency));
    }

    public void withdraw(int clientId, double amount) {
        bank.submitTransaction(new WithdrawTransaction(clientId, amount));
    }

    public void withdraw(int clientId, double amount, String currency) {
        bank.submitTransaction(new WithdrawTransaction(clientId, amount, currency));
    }

    public void exchangeCurrency(int clientId, String fromCurrency, String toCurrency, double amount) {
        bank.submitTransaction(new ExchangeTransaction(clientId, fromCurrency, toCurrency, amount));
    }

    public void transferFunds(int senderId, int receiverId, double amount) {
        bank.submitTransaction(new TransferTransaction(senderId, receiverId, amount));
    }
}