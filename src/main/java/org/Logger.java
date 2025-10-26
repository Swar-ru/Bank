package org;

// Реализация Logger
class Logger implements Observer {
    @Override
    public void update(String message) {
        System.out.println(Thread.currentThread().getName() + " - LOG: " + message +
                " [Time: " + System.currentTimeMillis() + "]");
    }
}