/*
 * Waiting For Moranis
 * Copyright (C) 2020-2026
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.adrienbricchi.waitingformoranis.service.tmdb;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.adrienbricchi.waitingformoranis.models.Movie;
import org.adrienbricchi.waitingformoranis.models.Release;
import org.adrienbricchi.waitingformoranis.models.Show;
import org.adrienbricchi.waitingformoranis.service.persistence.CustomTypeConverters;
import org.adrienbricchi.waitingformoranis.utils.ReleaseUtils;
import org.themoviedb.client.JSON;
import org.themoviedb.model.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static org.adrienbricchi.waitingformoranis.models.Release.Type.*;
import static org.adrienbricchi.waitingformoranis.utils.ReleaseUtils.countryLocale;


/**
 * Maps the generated TMDB client's responses onto the app's models.
 */
class TmdbMapper {

    static final String APPENDED_RELEASE_DATES = "release_dates";

    private static final String COVER_URL = "https://image.tmdb.org/t/p/w154%s";


    private TmdbMapper() {}


    static @NonNull Movie toMovie(@NonNull SearchMovie200ResponseResultsInner result) {
        Movie movie = new Movie(String.valueOf(result.getId()));
        movie.setTitle(result.getTitle());
        movie.setImageUrl(coverUrl(result.getPosterPath()));
        movie.setReleaseDate(TmdbDates.parse(result.getReleaseDate()));
        return movie;
    }


    static @NonNull Movie toMovie(@NonNull MovieDetails200Response details) throws IOException {
        Movie movie = new Movie(String.valueOf(details.getId()));
        movie.setTitle(details.getTitle());
        movie.setImageUrl(coverUrl(details.getPosterPath()));
        movie.setReleaseDate(TmdbDates.parse(details.getReleaseDate()));
        movie.setProductionStatus(new CustomTypeConverters().fromMovieStatusString(details.getStatus()));
        movie.setProductionCountries(details.getProductionCountries()
                                            .stream()
                                            .map(MovieDetails200ResponseProductionCountriesInner::getIso31661)
                                            .map(ReleaseUtils::countryLocale)
                                            .filter(Objects::nonNull)
                                            .collect(toSet()));
        movie.setReleaseDates(toReleases(appended(details.getAdditionalProperty(APPENDED_RELEASE_DATES), MovieReleaseDates200Response::fromJson)));
        return movie;
    }


    static @NonNull Show toShow(@NonNull SearchTv200ResponseResultsInner result) {
        Show show = new Show();
        show.setId(String.valueOf(result.getId()));
        show.setTitle(result.getName());
        show.setImageUrl(coverUrl(result.getPosterPath()));
        show.setReleaseDate(TmdbDates.parse(result.getFirstAirDate()));
        return show;
    }


    static @NonNull Show toShow(@NonNull TvSeriesDetails200Response details) throws IOException {
        Show show = new Show();
        show.setId(String.valueOf(details.getId()));
        show.setTitle(details.getName());
        show.setImageUrl(coverUrl(details.getPosterPath()));
        show.setReleaseDate(TmdbDates.parse(details.getFirstAirDate()));
        show.setProductionStatus(new CustomTypeConverters().fromShowStatusString(details.getStatus()));

        Optional<TvSeriesDetails200ResponseLastEpisodeToAir> last = Optional.ofNullable(details.getLastEpisodeToAir());
        show.setLastEpisodeAirDate(last.map(TvSeriesDetails200ResponseLastEpisodeToAir::getAirDate).map(TmdbDates::parse).orElse(null));
        show.setLastEpisodeNumber(last.map(TvSeriesDetails200ResponseLastEpisodeToAir::getEpisodeNumber).orElse(null));
        show.setLastEpisodeSeasonNumber(last.map(TvSeriesDetails200ResponseLastEpisodeToAir::getSeasonNumber).orElse(null));

        // The reference types next_episode_to_air as a bare object, it has the same shape as last_episode_to_air.
        Optional<TvSeriesDetails200ResponseLastEpisodeToAir> next = Optional.ofNullable(
                appended(details.getNextEpisodeToAir(), TvSeriesDetails200ResponseLastEpisodeToAir::fromJson));
        show.setNextEpisodeAirDate(next.map(TvSeriesDetails200ResponseLastEpisodeToAir::getAirDate).map(TmdbDates::parse).orElse(null));
        show.setNextEpisodeNumber(next.map(TvSeriesDetails200ResponseLastEpisodeToAir::getEpisodeNumber).orElse(null));
        show.setNextEpisodeSeasonNumber(next.map(TvSeriesDetails200ResponseLastEpisodeToAir::getSeasonNumber).orElse(null));
        return show;
    }


    static @Nullable String coverUrl(@Nullable String posterPath) {
        // https://www.themoviedb.org/talk/53c11d4ec3a3684cf4006400
        return (posterPath == null) ? null : String.format(COVER_URL, posterPath);
    }


    static @NonNull Release.Type toReleaseType(@Nullable Integer type) {
        // https://developer.themoviedb.org/reference/movie-release-dates
        switch ((type == null) ? 0 : type) {
            case 1:
                return PREMIERE;
            case 2:
                return THEATRICAL_LIMITED;
            case 3:
                return THEATRICAL;
            case 4:
                return DIGITAL;
            case 5:
                return PHYSICAL;
            case 6:
                return TV;
            default:
                return UNKNOWN;
        }
    }


    private static @NonNull List<Release> toReleases(@Nullable MovieReleaseDates200Response releaseDates) {

        if (releaseDates == null) {
            return new ArrayList<>();
        }

        return releaseDates.getResults()
                           .stream()
                           .flatMap(country -> country.getReleaseDates()
                                                      .stream()
                                                      .map(date -> new Release(
                                                              toReleaseType(date.getType()),
                                                              TmdbDates.parse(date.getReleaseDate()),
                                                              countryLocale(country.getIso31661()),
                                                              date.getNote()
                                                      )))
                           .collect(toList());
    }


    private interface JsonReader<T> {

        T fromJson(String json) throws IOException;

    }


    /**
     * Gson leaves the fields missing from the reference as plain maps, this reads one as the given generated model.
     */
    private static @Nullable <T> T appended(@Nullable Object value, @NonNull JsonReader<T> reader) throws IOException {
        return (value == null) ? null : reader.fromJson(JSON.getGson().toJson(value));
    }

}
