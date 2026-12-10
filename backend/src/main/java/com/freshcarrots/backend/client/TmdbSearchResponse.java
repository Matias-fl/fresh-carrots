package com.freshcarrots.backend.client;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record TmdbSearchResponse(int page,
                                 @JsonProperty("total_pages") int totalPages,
                                 List<Movie> results) {
public record Movie(Long id,
                        String title,
                        @JsonProperty("release_date") String releaseDate,
                        @JsonProperty("poster_path") String posterPath,
                        @JsonProperty("genre_ids") List<Integer> genreIds) {}
}