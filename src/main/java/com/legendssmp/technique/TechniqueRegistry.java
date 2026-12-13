package com.legendssmp.technique;

import com.legendssmp.essence.Essence;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Pairs each technique's behavior with its configured definition. */
public final class TechniqueRegistry {

    private final Map<String, Technique> behaviors = new HashMap<>();
    private Map<String, TechniqueSpec> specs = new LinkedHashMap<>();

    public void register(String id, Technique behavior) {
        if (behaviors.put(id, behavior) != null) {
            throw new IllegalStateException("Technique registered twice: " + id);
        }
    }

    public void specs(Map<String, TechniqueSpec> loaded) {
        if (!loaded.keySet().equals(behaviors.keySet())) {
            throw new IllegalStateException("Technique definitions and behaviors do not match");
        }
        specs = loaded;
    }

    public Optional<TechniqueSpec> spec(String id) {
        return Optional.ofNullable(specs.get(id));
    }

    public Technique behavior(String id) {
        return behaviors.get(id);
    }

    public Set<String> ids() {
        return specs.keySet();
    }

    /** An essence's techniques in unlock order. */
    public List<TechniqueSpec> of(Essence essence) {
        return specs.values().stream().filter(spec -> spec.essence() == essence)
                .sorted(Comparator.comparingInt(TechniqueSpec::level)).toList();
    }
}
