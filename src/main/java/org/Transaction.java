package org;

// Абстрактный класс для транзакций
abstract class Transaction {
    protected final int transactionId;
    protected final String type;
    protected boolean completed = false;
    protected boolean rolledBack = false;
    protected static int nextId = 1;

    public Transaction(String type) {
        this.transactionId = nextId++;
        this.type = type;
    }

    public abstract void process(Bank bank) throws Exception;
    public abstract void rollback(Bank bank) throws Exception;

    public boolean isCompleted() {
        return completed;
    }

    public boolean isRolledBack() {
        return rolledBack;
    }

    protected void markCompleted() {
        completed = true;
        rolledBack = false;
    }

    protected void markRolledBack() {
        rolledBack = true;
        completed = false;
    }
}
