package ru.astronika.example;

import ru.astronika.linotype.client.Browser;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Ordinary Java: records, objects, lists, lambda, helper methods and dynamic IDs. */
public final class AdvancedClient {
    record Entry(String name,int points) {}
    private static final List<Entry> entries=new ArrayList<>();

    private static int total() {
        IntUnaryOperator bonus = value -> value*2;
        return entries.stream().mapToInt(entry -> bonus.applyAsInt(entry.points())).sum();
    }

    private static void render() {
        Browser.text("total",Integer.toString(total()));
        Browser.text("count",Integer.toString(entries.size()));
        Browser.text("last",entries.isEmpty()?"—":entries.getLast().name());
    }

    public static void initialize() {
        Browser.restoreTheme("linotype-demo-theme","paper");
        render();
    }

    public static void add() {
        entries.add(new Entry("Запись "+(entries.size()+1),3));
        render();
    }

    public static void reset() {
        entries.clear();
        render();
    }

    public static void paper() { Browser.setTheme("linotype-demo-theme","paper"); }
    public static void dark() { Browser.setTheme("linotype-demo-theme","dark"); }
}
