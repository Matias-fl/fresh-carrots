package com.freshcarrots.backend.client;

import java.util.List;
import java.util.Map;

public record TmdbWatchResponse(Map<String, Pais> results) {
    public record Pais(String link,
                       List<TmdbProvidersResponse.Item> flatrate,
                       List<TmdbProvidersResponse.Item> free,
                       List<TmdbProvidersResponse.Item> ads,
                       List<TmdbProvidersResponse.Item> rent,
                       List<TmdbProvidersResponse.Item> buy) {}
}
