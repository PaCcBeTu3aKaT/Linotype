package ru.astronika.linotype.probe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Probe features that are not yet available in Linotype's restricted source compiler. */
public final class Main {
    record Value(int number) {}
    public static void main(String[] args) {
        List<Value> values = new ArrayList<>();
        for(int i=1;i<=4;i++) values.add(new Value(i));
        IntUnaryOperator twice = n -> n*2;
        int total=0;
        for(var value:values) total+=twice.applyAsInt(value.number());
        if(total!=20)throw new AssertionError("Unexpected result "+total);
        System.out.println("TEAVM_PROBE_OK="+total);
    }
}
