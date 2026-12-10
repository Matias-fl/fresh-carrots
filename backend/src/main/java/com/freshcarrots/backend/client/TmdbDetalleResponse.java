package com.freshcarrots.backend.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record  TmdbDetalleResponse(long id,
                                   String title,
                                   String overview,
                                   @JsonProperty("poster_path") String posterPath,
                                   @JsonProperty("release_date") String releaseDate,
                                   Integer runtime,
                                   @JsonProperty("vote_average") Double voteAverage,
                                   List<Genero> genres,
                                   Creditos credits,
                                   Videos videos) {

    public record Genero(String name) {
    }

    public record Creditos(@JsonProperty("cast") List<Miembro> cast, @JsonProperty("crew") List<Miembro> crew) {
    }

    public record Miembro(@JsonProperty("name") String name,
                          @JsonProperty("character") String character,
                          @JsonProperty("job") String job) {
    }

    public record Videos(List<Video> results) {
    }

    public record Video(String key, String site, String type, Boolean official) {
    }
}