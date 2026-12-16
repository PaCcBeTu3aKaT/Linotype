package ru.astronika.example;

import ru.astronika.linotype.client.Browser;

/** Ordinary Java client logic, compiled by Linotype's restricted web compiler. */
public class Counter {
    static int count = 0;
    static boolean dark = false;

    public static void increment() {
        count++;
        Browser.text("counter", "" + count);
        if (count == 5) {
            Browser.text("message", "Пять нажатий!");
        } else {
            Browser.text("message", "Счётчик работает в браузере.");
        }
    }

    public static void reset() {
        count = 0;
        Browser.text("counter", "" + count);
        Browser.text("message", "Счётчик сброшен.");
    }

    public static void toggle() {
        dark = !dark;
        if (dark) {
            Browser.text("toggle", "Состояние: включено");
        } else {
            Browser.text("toggle", "Состояние: выключено");
        }
    }
}
