package ru.astronika.linotype.ui;

import java.util.*;
import java.util.function.*;

/** Single UI-thread observable state. Updates are synchronous; use immutable values.
 * Reentrant writes to the same state during notification are rejected. */
public final class State<T> {
    @FunctionalInterface public interface Subscription extends AutoCloseable {
        @Override void close();
    }
    private T value;
    private final List<Listener<T>> listeners=new ArrayList<>();
    private boolean notifying;
    private record Listener<T>(Consumer<? super T> consumer) {}
    private State(T initial){value=Objects.requireNonNull(initial);}
    public static <T> State<T> of(T initial){return new State<>(initial);}
    public T get(){return value;}
    public void set(T next){
        Objects.requireNonNull(next);
        if(Objects.equals(value,next))return;
        if(notifying)throw new IllegalStateException("Reentrant state update");
        value=next;
        notifying=true;
        try{
            for(var listener:List.copyOf(listeners)){
                if(listeners.contains(listener))listener.consumer().accept(next);
            }
        }finally{notifying=false;}
    }
    public void update(UnaryOperator<T> operation){set(operation.apply(value));}
    public Subscription subscribe(Consumer<? super T> consumer){
        // Unique wrapper identity, even when the same consumer is registered twice.
        var listener=new Listener<T>(v->consumer.accept(v));
        Objects.requireNonNull(consumer);
        listeners.add(listener);
        return ()->listeners.remove(listener);
    }
    public Subscription bind(Consumer<? super T> consumer){
        consumer.accept(value);
        return subscribe(consumer);
    }
    public <R> Subscription bind(Function<? super T,? extends R> transform,Consumer<? super R> consumer){
        return bind(v->consumer.accept(transform.apply(v)));
    }
}
