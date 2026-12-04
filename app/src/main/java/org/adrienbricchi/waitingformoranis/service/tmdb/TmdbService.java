/*
 * Waiting For Moranis
 * Copyright (C) 2020-2025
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

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.adrienbricchi.waitingformoranis.models.Movie;
import org.adrienbricchi.waitingformoranis.models.Show;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

import static java.lang.String.format;
import static java.lang.System.currentTimeMillis;
import static org.adrienbricchi.waitingformoranis.BuildConfig.TMDB_KEY;


public class TmdbService {

    public static final String COVER_URL = "https://image.tmdb.org/t/p/w154%s";

    private static final String LOG_TAG = "TmdbService";

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final Map<String, Long> sDelaySinceLastRequest = new HashMap<>();
    private static final Long DELAY_TIMEOUT_MS = 30 * 60 * 1000L;

    private static final String SHARED_PREFERENCES_TMDB_API_KEY = "tmdb_api_key";

    private static final String HTTPS = "https";
    private static final String API_URL = "api.themoviedb.org";
    private static final String WEB_URL = "www.themoviedb.org";
    private static final String API_VERSION = "3";

    private static final String PATH_SEARCH = "search";
    private static final String PATH_MOVIE = "movie";
    private static final String PATH_TV = "tv";
    private static final String PATH_EDIT = "edit";
    private static final String PATH_SEASON = "season";
    private static final String PATH_RELEASE_DATES = "release_dates";

    private static final String PATH_QUERY_ACTIVE_NAV_ITEM = "active_nav_item";
    private static final String PATH_QUERY_RELEASE_INFORMATION = "release_information";
    private static final String PATH_QUERY_EPISODES = "episodes";
    private static final String PATH_QUERY_SEASONS = "seasons";

    private static final String API_KEY_PARAM = "api_key";
    private static final String LANGUAGE_PARAM = "language";
    private static final String QUERY_PARAM = "query";
    private static final String APPEND_TO_RESPONSE_PARAM = "append_to_response";


    private @NonNull final Context context;
    private final ObjectMapper objectMapper = new ObjectMapper();


    // <editor-fold desc="Constructor">


    public static Optional<TmdbService> init(@Nullable Context context) {
        return (context == null)
               ? Optional.empty()
               : Optional.of(new TmdbService(context));
    }


    private TmdbService(@NonNull Context context) {
        this.context = context;
    }


    // </editor-fold desc="Constructor">


    static boolean isRecentlyRefreshed(@Nullable Long lastRequestMillis, long nowMillis) {
        return (lastRequestMillis != null) && (nowMillis < lastRequestMillis + DELAY_TIMEOUT_MS);
    }


    public @NonNull Uri getEditReleaseDatesUrl(@NonNull Movie movie) {
        return new Uri.Builder()
                .scheme(HTTPS).authority(WEB_URL)
                .appendPath(PATH_MOVIE).appendPath(movie.getId()).appendPath(PATH_EDIT)
                .appendQueryParameter(PATH_QUERY_ACTIVE_NAV_ITEM, PATH_QUERY_RELEASE_INFORMATION)
                .build();
    }


    public @NonNull Uri getEditReleaseDatesUrl(@NonNull Show show) {

        if (show.getNextEpisodeSeasonNumber() != null) {

            // https://www.themoviedb.org/tv/85271-wandavision/season/1/edit?active_nav_item=episodes
            return new Uri.Builder()
                    .scheme(HTTPS).authority(WEB_URL)
                    .appendPath(PATH_TV).appendPath(show.getId())
                    .appendPath(PATH_SEASON).appendPath(String.valueOf(show.getNextEpisodeSeasonNumber()))
                    .appendPath(PATH_EDIT)
                    .appendQueryParameter(PATH_QUERY_ACTIVE_NAV_ITEM, PATH_QUERY_EPISODES)
                    .build();
        } else {

            // https://www.themoviedb.org/tv/85271-wandavision/edit?active_nav_item=seasons
            return new Uri.Builder()
                    .scheme(HTTPS).authority(WEB_URL)
                    .appendPath(PATH_TV).appendPath(show.getId()).appendPath(PATH_EDIT)
                    .appendQueryParameter(PATH_QUERY_ACTIVE_NAV_ITEM, PATH_QUERY_SEASONS)
                    .build();
        }

    }


    public void setPrivateApiKey(@Nullable String apiKey) {

        if (TextUtils.isEmpty(apiKey)) {
            apiKey = null;
        }

        PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                         .edit()
                         .putString(SHARED_PREFERENCES_TMDB_API_KEY, apiKey)
                         .apply();
    }


    public @NonNull Optional<String> getPrivateApiKey() {
        return Optional.ofNullable(PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                                                    .getString(SHARED_PREFERENCES_TMDB_API_KEY, null));
    }


    public void searchMovie(@NonNull String searchTerm,
                            @NonNull Consumer<List<? extends Movie>> onSuccess,
                            @NonNull Consumer<Exception> onError) {

        String url = new Uri.Builder()
                .scheme(HTTPS).authority(API_URL)
                .appendPath(API_VERSION).appendPath(PATH_SEARCH).appendPath(PATH_MOVIE)
                .appendQueryParameter(API_KEY_PARAM, getPrivateApiKey().orElse(TMDB_KEY))
                .appendQueryParameter(LANGUAGE_PARAM, Locale.getDefault().toLanguageTag())
                .appendQueryParameter(QUERY_PARAM, searchTerm)
                .build().toString();

        enqueue(url, new TypeReference<TmdbPage<TmdbMovie>>() {}, page -> onSuccess.accept(page.getResults()), onError);
    }


    public void searchShow(@NonNull String searchTerm,
                           @NonNull Consumer<List<? extends Show>> onSuccess,
                           @NonNull Consumer<Exception> onError) {

        String url = new Uri.Builder()
                .scheme(HTTPS).authority(API_URL)
                .appendPath(API_VERSION).appendPath(PATH_SEARCH).appendPath(PATH_TV)
                .appendQueryParameter(API_KEY_PARAM, getPrivateApiKey().orElse(TMDB_KEY))
                .appendQueryParameter(LANGUAGE_PARAM, Locale.getDefault().toLanguageTag())
                .appendQueryParameter(QUERY_PARAM, searchTerm)
                .build().toString();

        enqueue(url, new TypeReference<TmdbPage<TmdbShow>>() {}, page -> onSuccess.accept(page.getResults()), onError);
    }


    /**
     * Blocking, to be called from a worker thread.
     */
    public @Nullable Movie refreshMovie(@NonNull Movie oldMovie) {
        Log.v(LOG_TAG, "getMovie id:" + oldMovie.getId());

        // Delay test

        if (isRecentlyRefreshed(sDelaySinceLastRequest.get(oldMovie.getId()), currentTimeMillis())) {

            Log.i(LOG_TAG, format("getMovie postponed id:%s, timeout delay not yet finished", oldMovie.getId()));
            return null;
        }

        String url = new Uri.Builder()
                .scheme(HTTPS).authority(API_URL)
                .appendPath(API_VERSION).appendPath(PATH_MOVIE).appendPath(oldMovie.getId())
                .appendQueryParameter(APPEND_TO_RESPONSE_PARAM, PATH_RELEASE_DATES)
                .appendQueryParameter(API_KEY_PARAM, getPrivateApiKey().orElse(TMDB_KEY))
                .appendQueryParameter(LANGUAGE_PARAM, Locale.getDefault().toLanguageTag())
                .build().toString();

        Log.v(LOG_TAG, url);

        try (Response response = HTTP_CLIENT.newCall(new Request.Builder().url(url).build()).execute()) {
            String body = response.body().string();

            if (response.code() == 404 && readError(body).filter(e -> e.getStatusCode() == 34).isPresent()) {
                Log.w(LOG_TAG, format("getMovie deleted from IMDB id:%s title:%s", oldMovie.getId(), oldMovie.getTitle()));
                oldMovie.setProductionStatus(Movie.Status.CANCELED);
                return oldMovie;
            }

            if (!response.isSuccessful()) {
                Log.w(LOG_TAG, format("getMovie failed id:%s status:%d", oldMovie.getId(), response.code()));
                return null;
            }

            Movie movie = objectMapper.readValue(body, TmdbMovie.class);
            Log.d(LOG_TAG, format("getMovie successful id:%s title:%s", movie.getId(), movie.getTitle()));
            sDelaySinceLastRequest.put(movie.getId(), currentTimeMillis());
            return movie;
        }
        catch (IOException | JacksonException e) {
            Log.w(LOG_TAG, e);
            return null;
        }
    }


    /**
     * Blocking, to be called from a worker thread.
     */
    public @Nullable Show getShow(@NonNull String id) {
        Log.v(LOG_TAG, "getShow id:" + id);

        // Delay test

        if (isRecentlyRefreshed(sDelaySinceLastRequest.get(id), currentTimeMillis())) {

            Log.i(LOG_TAG, format("getShow postponed id:%s, timeout delay not yet finished", id));
            return null;
        }

        String url = new Uri.Builder()
                .scheme(HTTPS).authority(API_URL)
                .appendPath(API_VERSION).appendPath(PATH_TV).appendPath(id)
                .appendQueryParameter(APPEND_TO_RESPONSE_PARAM, PATH_RELEASE_DATES)
                .appendQueryParameter(API_KEY_PARAM, getPrivateApiKey().orElse(TMDB_KEY))
                .appendQueryParameter(LANGUAGE_PARAM, Locale.getDefault().toLanguageTag())
                .build().toString();

        Log.v(LOG_TAG, url);

        try (Response response = HTTP_CLIENT.newCall(new Request.Builder().url(url).build()).execute()) {

            if (!response.isSuccessful()) {
                Log.w(LOG_TAG, format("getShow failed id:%s status:%d", id, response.code()));
                return null;
            }

            TmdbShow tmdbShow = objectMapper.readValue(response.body().string(), TmdbShow.class);
            sDelaySinceLastRequest.put(tmdbShow.getId(), currentTimeMillis());
            return tmdbShow;
        }
        catch (IOException | JacksonException e) {
            Log.w(LOG_TAG, e);
            return null;
        }
    }


    /**
     * Callbacks run on the main thread.
     */
    private <T> void enqueue(@NonNull String url, @NonNull TypeReference<T> type, @NonNull Consumer<T> onSuccess, @NonNull Consumer<Exception> onError) {

        HTTP_CLIENT.newCall(new Request.Builder().url(url).build()).enqueue(new Callback() {

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                MAIN_HANDLER.post(() -> onError.accept(e));
            }


            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (response) {
                    if (!response.isSuccessful()) {
                        throw new IOException(format("TMDB responded %d to %s", response.code(), call.request().url().encodedPath()));
                    }
                    T result = objectMapper.readValue(response.body().string(), type);
                    MAIN_HANDLER.post(() -> onSuccess.accept(result));
                }
                catch (IOException | JacksonException e) {
                    MAIN_HANDLER.post(() -> onError.accept(e));
                }
            }

        });
    }


    private @NonNull Optional<TmdbError> readError(@NonNull String body) {
        try {
            return Optional.ofNullable(objectMapper.readValue(body, TmdbError.class));
        }
        catch (JacksonException e) {
            return Optional.empty();
        }
    }


}
