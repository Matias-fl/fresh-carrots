package com.freshcarrots.backend.client;

import java.util.List;

public record TmdbGenerosResponse(List<Item> genres) {
    public record Item(int id, String name) {}
}

