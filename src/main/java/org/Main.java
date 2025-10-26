package org;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        // Создание банка с 3 кассами
        Bank bank = new Bank(3);

        // Добавление клиентов
        bank.addClient(new Client(1, 1000.0, "USD"));
        bank.addClient(new Client(2, 500.0, "EUR"));
        bank.addClient(new Client(3, 750.0, "GBP"));
        bank.addClient(new Client(4, 10000.0, "JPY"));

        // Получение ссылок на кассы для демонстрации
        Cashier cashier1 = bank.getCashiers().get(0);

        // Симуляция различных операций
        System.out.println("=== НАЧАЛО СИМУЛЯЦИИ ===");

        // Депозиты и снятия
        cashier1.deposit(1, 200.0);
        cashier1.withdraw(2, 100.0);

        // Переводы между клиентами
        cashier1.transferFunds(1, 2, 150.0);

        // Обмен валют
        cashier1.exchangeCurrency(1, "USD", "EUR", 100.0);

        // Добавление нескольких операций для демонстрации работы очереди
        for (int i = 0; i < 5; i++) {
            int clientId = (i % 4) + 1;
            cashier1.deposit(clientId, 50.0 * (i + 1));
        }

        // Даем время на обработку транзакций
        Thread.sleep(5000);

        // Печать итоговых балансов
        bank.printClientBalances();

        // Завершение работы
        Thread.sleep(2000);
        bank.shutdown();

        System.out.println("=== СИМУЛЯЦИЯ ЗАВЕРШЕНА ===");
    }
}
