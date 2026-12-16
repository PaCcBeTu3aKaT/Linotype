package ru.astronika.linotype.client;

import ru.astronika.linotype.core.BuildDiagnostic;
import javax.tools.*;
import java.util.*;

/** Retains javac's source coordinates and diagnostic codes without losing older exception contracts. */
public final class CompilationDiagnostics extends IllegalArgumentException {
    private final List<BuildDiagnostic> diagnostics;
    public CompilationDiagnostics(List<BuildDiagnostic> diagnostics) {
        super(diagnostics.stream().map(BuildDiagnostic::format).reduce((a,b)->a+"\n"+b).orElse("Compilation failed"));
        this.diagnostics=List.copyOf(diagnostics);
    }
    public List<BuildDiagnostic> diagnostics(){return diagnostics;}

    public static void requireValid(DiagnosticCollector<JavaFileObject> collector,String stage) {
        var errors=collector.getDiagnostics().stream().filter(d->d.getKind()==Diagnostic.Kind.ERROR)
            .map(d->new BuildDiagnostic(d.getCode(),BuildDiagnostic.Severity.ERROR,stage,
                d.getSource()==null?null:d.getSource().getName(),d.getLineNumber(),d.getColumnNumber(),d.getMessage(Locale.ROOT))).toList();
        if(!errors.isEmpty())throw new CompilationDiagnostics(errors);
    }

    public static List<BuildDiagnostic> from(Throwable error,String stage,String file) {
        for(Throwable cause=error;cause!=null;cause=cause.getCause()) {
            if(cause instanceof CompilationDiagnostics structured)return structured.diagnostics();
            if(cause.getCause()==cause)break;
        }
        return List.of(new BuildDiagnostic("linotype."+stage,BuildDiagnostic.Severity.ERROR,stage,
            file,-1,-1,Objects.toString(error.getMessage(),error.getClass().getSimpleName())));
    }
}
