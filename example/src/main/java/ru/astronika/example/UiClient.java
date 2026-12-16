package ru.astronika.example;

import ru.astronika.linotype.ui.State;
import ru.astronika.linotype.ui.Bindings;
import ru.astronika.linotype.client.Browser;

public final class UiClient {
    private static final State<String> name=State.of("");
    private static final State<Boolean> enabled=State.of(true);
    private static final State<String> mode=State.of("basic");
    private static final State<Integer> amount=State.of(3);
    private static final State<Integer> count=State.of(0);

    public static void initialize(){
        Bindings.text(name,"greeting",v->v.isBlank()?"Hello":"Hello, "+v);
        Bindings.value(name,"name");
        Bindings.checked(enabled,"enabled");
        enabled.bind(v->Browser.setDisabled("add",!v));
        Bindings.value(mode,"mode");
        Bindings.text(mode,"selected",v->v.equals("basic")?"Basic":"Advanced");
        amount.bind(v->Browser.setValue("amount",Integer.toString(v)));
        Bindings.text(amount,"quantity",String::valueOf);
        Bindings.text(count,"total",String::valueOf);
    }
    public static void nameChanged(){name.set(Browser.value("name"));}
    public static void enabledChanged(){enabled.set(Browser.checked("enabled"));}
    public static void modeChanged(){mode.set(Browser.value("mode"));}
    public static void amountChanged(){amount.set(Integer.parseInt(Browser.value("amount")));}
    public static void add(){if(enabled.get())count.update(v->v+amount.get()*(mode.get().equals("advanced")?2:1));}
    public static void reset(){
        name.set("");enabled.set(true);mode.set("basic");amount.set(3);count.set(0);
    }
}
