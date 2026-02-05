package com.solfoundry.ingestion.sources;

import com.solfoundry.ingestion.domain.SourceType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class AdapterRegistry {
  private final Map<SourceType, FeedbackSourceAdapter> adapters = new EnumMap<>(SourceType.class);

  public AdapterRegistry(List<FeedbackSourceAdapter> adapterList) {
    for (var a : adapterList) {
      adapters.put(a.supportedType(), a);
    }
  }

  public FeedbackSourceAdapter get(SourceType type) {
    var a = adapters.get(type);
    if (a == null) throw new IllegalArgumentException("No adapter registered for type: " + type);
    return a;
  }
}
