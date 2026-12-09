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

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.themoviedb.api.DefaultApi;
import org.themoviedb.client.ApiClient;
import org.themoviedb.client.ApiException;
import org.themoviedb.model.MovieDetails200Response;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;


/**
 * Runs the generated client, built against OkHttp 4, on the app's OkHttp.
 */
public class TmdbClientTest {

    private final MockWebServer server = new MockWebServer();
    private DefaultApi api;


    @BeforeEach
    public void startServer() throws IOException {
        server.start();
        api = new DefaultApi(new ApiClient(new OkHttpClient()).setBasePath(server.url("").toString().replaceAll("/$", "")));
    }


    @AfterEach
    public void stopServer() {
        server.close();
    }


    @Test
    public void movieDetails() throws ApiException, InterruptedException {
        server.enqueue(new MockResponse.Builder()
                               .code(200)
                               .addHeader("Content-Type", "application/json")
                               .body("{\"id\":577922,\"title\":\"Tenet\",\"release_dates\":{\"results\":[]}}")
                               .build());

        MovieDetails200Response movie = api.movieDetails(577922, "release_dates", "fr-FR");

        assertEquals("Tenet", movie.getTitle());
        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/3/movie/577922", request.getUrl().encodedPath());
        assertEquals("release_dates", request.getUrl().queryParameter("append_to_response"));
        assertEquals("fr-FR", request.getUrl().queryParameter("language"));
    }


    @Test
    public void readAccessTokenIsSentAsBearer() throws ApiException, InterruptedException {
        server.enqueue(new MockResponse.Builder()
                               .code(200)
                               .addHeader("Content-Type", "application/json")
                               .body("{\"id\":1}")
                               .build());

        new DefaultApi(TmdbService.newApiClient(new OkHttpClient(), "read-access-token").setBasePath(api.getApiClient().getBasePath()))
                .movieDetails(1, null, null);

        RecordedRequest request = server.takeRequest();
        assertEquals("Bearer read-access-token", request.getHeaders().get("Authorization"));
        assertNull(request.getUrl().queryParameter("api_key"));
    }


    @Test
    public void errorKeepsStatusAndBody() {
        server.enqueue(new MockResponse.Builder()
                               .code(404)
                               .addHeader("Content-Type", "application/json")
                               .body("{\"success\":false,\"status_code\":34}")
                               .build());

        ApiException exception = assertThrows(ApiException.class, () -> api.movieDetails(1, null, null));

        assertEquals(404, exception.getCode());
        assertTrue(TmdbService.isResourceNotFound(exception));
    }

}
