package org;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class Bank {
    private final ConcurrentHashMap<Integer, Client> clients = new ConcurrentHashMap<>();
    private final List<Cashier> cashiers = new ArrayList<>();
    private final ConcurrentHashMap<String, Double> exchangeRates = new ConcurrentHashMap<>();
    private final LinkedBlockingQueue<Transaction> transactionQueue = new LinkedBlockingQueue<>();
    private final List<Observer> observers = Collections.synchronizedList(new ArrayList<>());
    private final ScheduledThreadPoolExecutor rateUpdateExecutor;
    private volatile boolean shutdown = false;
    private final Random random = new Random();

    public Bank(int numberOfCashiers) {
        initializeExchangeRates();

        for (int i = 1; i <= numberOfCashiers; i++) {
            Cashier cashier = new Cashier(i, this);
            cashiers.add(cashier);
            cashier.start();
        }

        rateUpdateExecutor = new ScheduledThreadPoolExecutor(1);
        rateUpdateExecutor.scheduleAtFixedRate(this::updateExchangeRates, 0, 3, TimeUnit.SECONDS);

        addObserver(new Logger());
        notifyObservers("Банк инициализирован с " + numberOfCashiers + " кассами");
    }

    public List<Cashier> getCashiers() {
        return new ArrayList<>(cashiers);
    }

    private void initializeExchangeRates() {
        exchangeRates.put("USD", 1.0);
        exchangeRates.put("EUR", 0.85);
        exchangeRates.put("GBP", 0.73);
        exchangeRates.put("JPY", 110.0);
        exchangeRates.put("RUB", 75.0);
        exchangeRates.put("CNY", 6.45);
    }

    private void updateExchangeRates() {
        if (shutdown) return;

        for (String currency : exchangeRates.keySet()) {
            if (!currency.equals("USD")) {
                double currentRate = exchangeRates.get(currency);
                double change = (random.nextDouble() * 0.1) - 0.05;
                double newRate = Math.max(0.01, currentRate * (1 + change));
                exchangeRates.put(currency, newRate);
            }
        }
        notifyObservers("Курсы валют обновлены: " + exchangeRates);
    }

    // УПРАВЛЕНИЕ КОНКУРЕНТНЫМ ДОСТУПОМ С УПОРЯДОЧЕННОЙ БЛОКИРОВКОЙ
    private void lockClientsInOrder(Client client1, Client client2) {
        Client first = client1.getId() < client2.getId() ? client1 : client2;
        Client second = client1.getId() < client2.getId() ? client2 : client1;

        synchronized (first) {
            synchronized (second) {
                // Клиенты заблокированы в правильном порядке
            }
        }
    }

    // ОСНОВНЫЕ БАНКОВСКИЕ ОПЕРАЦИИ
    public void processDeposit(int clientId, double amount) throws Exception {
        processDeposit(clientId, amount, null);
    }

    public void processDeposit(int clientId, double amount, String currency) throws Exception {
        Client client = getClient(clientId);
        String targetCurrency = (currency != null) ? currency : client.getMainCurrency();

        synchronized (client) {
            client.deposit(targetCurrency, amount);
        }

        notifyObservers(String.format("Депозит: клиент %d пополнил на %.2f %s. Балансы: %s",
                clientId, amount, targetCurrency, client.getAllBalances()));
    }

    public void processWithdraw(int clientId, double amount) throws Exception {
        processWithdraw(clientId, amount, null);
    }

    public void processWithdraw(int clientId, double amount, String currency) throws Exception {
        Client client = getClient(clientId);
        String targetCurrency = (currency != null) ? currency : client.getMainCurrency();

        synchronized (client) {
            client.withdraw(targetCurrency, amount);
        }

        notifyObservers(String.format("Снятие: клиент %d снял %.2f %s. Балансы: %s",
                clientId, amount, targetCurrency, client.getAllBalances()));
    }

    // УЛУЧШЕННЫЙ ПЕРЕВОД С АВТОМАТИЧЕСКОЙ КОНВЕРТАЦИЕЙ ВАЛЮТ
    public void processTransfer(int senderId, int receiverId, double amount, TransferTransaction transaction) throws Exception {
        Client sender = getClient(senderId);
        Client receiver = getClient(receiverId);

        // Упорядоченная блокировка для предотвращения deadlock
        lockClientsInOrder(sender, receiver);

        String senderCurrency = sender.getMainCurrency();
        String receiverCurrency = receiver.getMainCurrency();

        if (senderCurrency.equals(receiverCurrency)) {
            // Перевод в одной валюте
            sender.withdraw(senderCurrency, amount);
            receiver.deposit(receiverCurrency, amount);

            transaction.setCurrencyInfo(senderCurrency, receiverCurrency, 1.0, amount);

            notifyObservers(String.format("Перевод: клиент %d -> клиент %d сумма %.2f %s",
                    senderId, receiverId, amount, senderCurrency));
        } else {
            // Автоматическая конвертация валют
            double exchangeRate = getExchangeRate(senderCurrency, receiverCurrency);
            double convertedAmount = amount * exchangeRate;

            sender.withdraw(senderCurrency, amount);
            receiver.deposit(receiverCurrency, convertedAmount);

            transaction.setCurrencyInfo(senderCurrency, receiverCurrency, exchangeRate, convertedAmount);

            notifyObservers(String.format("Перевод с конвертацией: клиент %d(%s) -> клиент %d(%s) сумма %.2f->%.2f по курсу %.4f",
                    senderId, senderCurrency, receiverId, receiverCurrency,
                    amount, convertedAmount, exchangeRate));
        }
    }

    // ОТКАТ ПЕРЕВОДА
    public void rollbackTransfer(int senderId, int receiverId, double amount,
                                 String senderCurrency, String receiverCurrency, double convertedAmount) throws Exception {
        Client sender = getClient(senderId);
        Client receiver = getClient(receiverId);

        lockClientsInOrder(sender, receiver);

        if (senderCurrency.equals(receiverCurrency)) {
            receiver.withdraw(receiverCurrency, amount);
            sender.deposit(senderCurrency, amount);
        } else {
            receiver.withdraw(receiverCurrency, convertedAmount);
            sender.deposit(senderCurrency, amount);
        }

        notifyObservers(String.format("ОТКАТ ПЕРЕВОДА: клиент %d <- клиент %d", senderId, receiverId));
    }

    // УЛУЧШЕННЫЙ ОБМЕН ВАЛЮТ
    public void processExchange(int clientId, String fromCurrency, String toCurrency, double amount,
                                ExchangeTransaction transaction) throws Exception {
        Client client = getClient(clientId);

        synchronized (client) {
            if (!client.hasCurrency(fromCurrency)) {
                throw new Exception("У клиента нет счета в валюте " + fromCurrency);
            }

            double exchangeRate = getExchangeRate(fromCurrency, toCurrency);
            double convertedAmount = amount * exchangeRate;

            client.withdraw(fromCurrency, amount);
            client.deposit(toCurrency, convertedAmount);

            transaction.setExchangeResult(exchangeRate, convertedAmount);

            notifyObservers(String.format("Обмен валют: клиент %d обменял %.2f %s на %.2f %s по курсу %.4f. Балансы: %s",
                    clientId, amount, fromCurrency, convertedAmount, toCurrency,
                    exchangeRate, client.getAllBalances()));
        }
    }

    // ОТКАТ ОБМЕНА ВАЛЮТ
    public void rollbackExchange(int clientId, String fromCurrency, String toCurrency,
                                 double amount, double convertedAmount) throws Exception {
        Client client = getClient(clientId);

        synchronized (client) {
            client.withdraw(toCurrency, convertedAmount);
            client.deposit(fromCurrency, amount);
        }

        notifyObservers(String.format("ОТКАТ ОБМЕНА: клиент %d %s<->%s", clientId, fromCurrency, toCurrency));
    }

    // ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ
    public void addClient(Client client) {
        clients.put(client.getId(), client);
        notifyObservers("Добавлен новый клиент: " + client);
    }

    public Client getClient(int clientId) throws Exception {
        Client client = clients.get(clientId);
        if (client == null) {
            throw new Exception("Клиент с ID " + clientId + " не найден");
        }
        return client;
    }

    public double getExchangeRate(String fromCurrency, String toCurrency) throws Exception {
        if (!exchangeRates.containsKey(fromCurrency) || !exchangeRates.containsKey(toCurrency)) {
            throw new Exception("Неизвестная валюта: " + fromCurrency + " или " + toCurrency);
        }

        if (fromCurrency.equals(toCurrency)) {
            return 1.0;
        }

        double fromRate = exchangeRates.get(fromCurrency);
        double toRate = exchangeRates.get(toCurrency);

        return toRate / fromRate;
    }

    // УПРАВЛЕНИЕ ОЧЕРЕДЬЮ ТРАНЗАКЦИЙ
    public void submitTransaction(Transaction transaction) {
        if (!shutdown) {
            transactionQueue.offer(transaction);
            notifyObservers("Транзакция добавлена в очередь: " + transaction);
        }
    }

    public Transaction getNextTransaction() throws InterruptedException {
        return transactionQueue.poll(100, TimeUnit.MILLISECONDS);
    }

    public boolean isTransactionQueueEmpty() {
        return transactionQueue.isEmpty();
    }

    // OBSERVER PATTERN
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    public void notifyObservers(String message) {
        synchronized (observers) {
            for (Observer observer : observers) {
                observer.update(message);
            }
        }
    }

    // ЗАВЕРШЕНИЕ РАБОТЫ
    public void shutdown() {
        shutdown = true;
        rateUpdateExecutor.shutdown();

        // Ждем завершения обработки очереди
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        for (Cashier cashier : cashiers) {
            cashier.stopCashier();
        }

        try {
            for (Cashier cashier : cashiers) {
                cashier.join(5000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Статистика
        int totalProcessed = cashiers.stream().mapToInt(Cashier::getProcessedCount).sum();
        int totalFailed = cashiers.stream().mapToInt(Cashier::getFailedCount).sum();

        notifyObservers(String.format("Банк завершил работу. Итого: обработано %d, ошибок %d",
                totalProcessed, totalFailed));
    }

    public Map<String, Double> getExchangeRates() {
        return new HashMap<>(exchangeRates);
    }

    public void printClientBalances() {
        notifyObservers("=== ТЕКУЩИЕ БАЛАНСЫ КЛИЕНТОВ ===");
        for (Client client : clients.values()) {
            notifyObservers("  " + client);
        }
        notifyObservers("=== КУРСЫ ВАЛЮТ ===");
        notifyObservers("  " + exchangeRates);
    }

    public void printStatistics() {
        notifyObservers("=== СТАТИСТИКА КАСС ===");
        for (Cashier cashier : cashiers) {
            notifyObservers(String.format("  Касса %d: обработано %d, ошибок %d",
                    cashier.getId(), cashier.getProcessedCount(), cashier.getFailedCount()));
        }
    }
}
