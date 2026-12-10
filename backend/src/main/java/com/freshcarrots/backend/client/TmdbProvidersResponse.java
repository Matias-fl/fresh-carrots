package com.freshcarrots.backend.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public record TmdbProvidersResponse(List<Item> results) {
    public record Item(@JsonProperty("provider_id") int id,
                       @JsonProperty("provider_name") String name,
                       @JsonProperty("logo_path") String logoPath,
                       @JsonProperty("display_priority") Integer displayPriority,
                       @JsonProperty("display_priorities") Map<String, Integer> displayPriorities) {}
}