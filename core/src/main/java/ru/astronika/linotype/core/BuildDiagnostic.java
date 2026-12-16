package ru.astronika.linotype.core;

import java.util.Objects;

/** A diagnostic suitable for CLI, editor and future Studio integration. */
public record BuildDiagnostic(String code, Severity severity, String stage,
                              String file, long line, long column, String message) {
    public enum Severity { ERROR, WARNING, INFO }
    public BuildDiagnostic {
        Objects.requireNonNull(code); Objects.requireNonNull(severity);
        Objects.requireNonNull(stage); Objects.requireNonNull(message);
        if(line < -1 || column < -1)throw new IllegalArgumentException("Invalid source position");
    }
    public String format() {
        String location=file==null?"":file+(line>0?":"+line+(column>0?":"+column:""):"")+": ";
        return location+severity+" ["+code+"] "+message;
    }
}
