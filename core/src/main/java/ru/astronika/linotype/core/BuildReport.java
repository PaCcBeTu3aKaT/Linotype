package ru.astronika.linotype.core;

import java.util.List;
import tools.jackson.databind.json.JsonMapper;

/** Timings are wall-clock durations in milliseconds, not benchmark estimates. */
public record BuildReport(boolean success, String backend, boolean clientCacheHit,
                          List<Stage> stages,List<BuildDiagnostic> diagnostics) {
    public record Stage(String name,long milliseconds) {}
    public BuildReport {
        stages=List.copyOf(stages);diagnostics=List.copyOf(diagnostics);
    }
    public String json() {
        return JsonMapper.builder().build().writeValueAsString(this);
    }
}
