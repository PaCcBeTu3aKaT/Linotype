package ru.astronika.linotype.ui;

import ru.astronika.linotype.client.Browser;
import java.util.function.Function;

/** One-way state-to-view bindings. Input handlers explicitly write back to the state. */
public final class Bindings {
    private Bindings(){}
    public static <T> State.Subscription text(State<T> state,String id,Function<? super T,String> format){
        return state.bind(format,value->Browser.text(id,value));
    }
    public static State.Subscription value(State<String> state,String id){
        return state.bind(value->Browser.setValue(id,value));
    }
    public static State.Subscription checked(State<Boolean> state,String id){
        return state.bind(value->Browser.setChecked(id,value));
    }
    public static State.Subscription disabled(State<Boolean> state,String id){
        return state.bind(value->Browser.setDisabled(id,value));
    }
}
