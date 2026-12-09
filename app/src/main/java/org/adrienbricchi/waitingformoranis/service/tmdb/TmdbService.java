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

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import okhttp3.OkHttpClient;
import org.adrienbricchi.waitingformoranis.models.Movie;
import org.adrienbricchi.waitingformoranis.models.Show;
import org.themoviedb.api.DefaultApi;
import org.themoviedb.client.ApiCallback;
import org.themoviedb.client.ApiClient;
import org.themoviedb.client.ApiException;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

import static java.lang.String.format;
import static java.lang.System.currentTimeMillis;
import static java.util.stream.Collectors.toList;
import static org.adrienbricchi.waitingformoranis.BuildConfig.TMDB_READ_ACCESS_TOKEN;
import static org.adrienbricchi.waitingformoranis.service.tmdb.TmdbMapper.APPENDED_RELEASE_DATES;

public class TmdbService {

    private static final String LOG_TAG = "TmdbService";

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final Map<String, Long> sDelaySinceLastRequest = new HashMap<>();
    private static final Long DELAY_TIMEOUT_MS = 30 * 60 * 1000L;
    private static final int STATUS_CODE_RESOURCE_NOT_FOUND = 34;

    private static final String SHARED_PREFERENCES_TMDB_READ_ACCESS_TOKEN = "tmdb_read_access_token";
    private static final String SHARED_PREFERENCES_LEGACY_TMDB_API_KEY = "tmdb_api_key";

    private static final String HTTPS = "https";
    private static final String WEB_URL = "www.themoviedb.org";

    private static final String PATH_MOVIE = "movie";
    private static final String PATH_TV = "tv";
    private static final String PATH_EDIT = "edit";
    private static final String PATH_SEASON = "season";

    private static final String PATH_QUERY_ACTIVE_NAV_ITEM = "active_nav_item";
    private static final String PATH_QUERY_RELEASE_INFORMATION = "release_information";
    private static final String PATH_QUERY_EPISODES = "episodes";
    private static final String PATH_QUERY_SEASONS = "seasons";

    private static final String BEARER = "Bearer";


    private @NonNull final Context context;
    private @NonNull final DefaultApi api;


    // <editor-fold desc="Constructor">


    public static Optional<TmdbService> init(@Nullable Context context) {
        return (context == null)
               ? Optional.empty()
               : Optional.of(new TmdbService(context));
    }


    private TmdbService(@NonNull Context context) {
        this.context = context;
        removeLegacyApiKey();
        this.api = new DefaultApi(newApiClient(HTTP_CLIENT, getPrivateReadAccessToken().orElse(TMDB_READ_ACCESS_TOKEN)));
    }


    static @NonNull ApiClient newApiClient(@NonNull OkHttpClient httpClient, @NonNull String readAccessToken) {
        ApiClient apiClient = new ApiClient(httpClient);
        apiClient.setApiKeyPrefix(BEARER);
        apiClient.setApiKey(readAccessToken);
        return apiClient;
    }


    /**
     * Earlier versions stored a v3 API key from the Settings, TMDB now gets a v4 read access token.
     */
    private void removeLegacyApiKey() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        if (preferences.contains(SHARED_PREFERENCES_LEGACY_TMDB_API_KEY)) {
            preferences.edit().remove(SHARED_PREFERENCES_LEGACY_TMDB_API_KEY).apply();
        }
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


    public void setPrivateReadAccessToken(@Nullable String readAccessToken) {

        if (TextUtils.isEmpty(readAccessToken)) {
            readAccessToken = null;
        }

        PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                         .edit()
                         .putString(SHARED_PREFERENCES_TMDB_READ_ACCESS_TOKEN, readAccessToken)
                         .apply();
    }


    public @NonNull Optional<String> getPrivateReadAccessToken() {
        return Optional.ofNullable(PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                                                    .getString(SHARED_PREFERENCES_TMDB_READ_ACCESS_TOKEN, null));
    }


    public void searchMovie(@NonNull String searchTerm,
                            @NonNull Consumer<List<? extends Movie>> onSuccess,
                            @NonNull Consumer<Exception> onError) {
        try {
            api.searchMovieAsync(searchTerm, null, language(), null, null, null, null, mainThreadCallback(
                    page -> page.getResults().stream().map(TmdbMapper::toMovie).collect(toList()),
                    onSuccess,
                    onError
            ));
        }
        catch (ApiException e) {
            onError.accept(e);
        }
    }


    public void searchShow(@NonNull String searchTerm,
                           @NonNull Consumer<List<? extends Show>> onSuccess,
                           @NonNull Consumer<Exception> onError) {
        try {
            api.searchTvAsync(searchTerm, null, null, language(), null, null, mainThreadCallback(
                    page -> page.getResults().stream().map(TmdbMapper::toShow).collect(toList()),
                    onSuccess,
                    onError
            ));
        }
        catch (ApiException e) {
            onError.accept(e);
        }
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

        try {
            Movie movie = TmdbMapper.toMovie(api.movieDetails(Integer.valueOf(oldMovie.getId()), APPENDED_RELEASE_DATES, language()));
            Log.d(LOG_TAG, format("getMovie successful id:%s title:%s", movie.getId(), movie.getTitle()));
            sDelaySinceLastRequest.put(movie.getId(), currentTimeMillis());
            return movie;
        }
        catch (ApiException e) {

            if (isResourceNotFound(e)) {
                Log.w(LOG_TAG, format("getMovie deleted from IMDB id:%s title:%s", oldMovie.getId(), oldMovie.getTitle()));
                oldMovie.setProductionStatus(Movie.Status.CANCELED);
                return oldMovie;
            }

            Log.w(LOG_TAG, format("getMovie failed id:%s status:%d", oldMovie.getId(), e.getCode()), e);
            return null;
        }
        catch (IOException | RuntimeException e) {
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

        try {
            Show show = TmdbMapper.toShow(api.tvSeriesDetails(Integer.valueOf(id), null, language()));
            sDelaySinceLastRequest.put(show.getId(), currentTimeMillis());
            return show;
        }
        catch (ApiException e) {
            Log.w(LOG_TAG, format("getShow failed id:%s status:%d", id, e.getCode()), e);
            return null;
        }
        catch (IOException | RuntimeException e) {
            Log.w(LOG_TAG, e);
            return null;
        }
    }


    private static @NonNull String language() {
        return Locale.getDefault().toLanguageTag();
    }


    /**
     * TMDB answers a 404 with its own status code 34 when the movie was deleted.
     */
    static boolean isResourceNotFound(@NonNull ApiException e) {

        if ((e.getCode() != 404) || TextUtils.isEmpty(e.getResponseBody())) {
            return false;
        }

        try {
            JsonElement statusCode = JsonParser.parseString(e.getResponseBody()).getAsJsonObject().get("status_code");
            return (statusCode != null) && statusCode.isJsonPrimitive() && (statusCode.getAsInt() == STATUS_CODE_RESOURCE_NOT_FOUND);
        }
        catch (JsonParseException | IllegalStateException | NumberFormatException ignored) {
            return false;
        }
    }


    /**
     * Callbacks run on the main thread.
     */
    private static @NonNull <T, R> ApiCallback<T> mainThreadCallback(@NonNull Function<T, R> mapper,
                                                                      @NonNull Consumer<? super R> onSuccess,
                                                                      @NonNull Consumer<Exception> onError) {
        return new ApiCallback<>() {

            @Override
            public void onFailure(ApiException e, int statusCode, Map<String, List<String>> responseHeaders) {
                MAIN_HANDLER.post(() -> onError.accept(e));
            }


            @Override
            public void onSuccess(T result, int statusCode, Map<String, List<String>> responseHeaders) {
                try {
                    R mapped = mapper.apply(result);
                    MAIN_HANDLER.post(() -> onSuccess.accept(mapped));
                }
                catch (RuntimeException e) {
                    MAIN_HANDLER.post(() -> onError.accept(e));
                }
            }


            @Override
            public void onUploadProgress(long bytesWritten, long contentLength, boolean done) {}


            @Override
            public void onDownloadProgress(long bytesRead, long contentLength, boolean done) {}

        };
    }


}
