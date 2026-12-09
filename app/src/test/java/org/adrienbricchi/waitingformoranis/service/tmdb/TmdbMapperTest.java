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

import org.adrienbricchi.waitingformoranis.models.FuzzyDate;
import org.adrienbricchi.waitingformoranis.models.Movie;
import org.adrienbricchi.waitingformoranis.models.Show;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.themoviedb.client.JSON;
import org.themoviedb.model.SearchMovie200Response;
import org.themoviedb.model.SearchTv200Response;

import static org.adrienbricchi.waitingformoranis.models.Release.Type.*;
import static org.junit.jupiter.api.Assertions.*;


public class TmdbMapperTest {


    @Nested
    class SearchMovie {

        @Test
        public void mapsResult() {
            Movie movie = TmdbMapper.toMovie(JSON.getMapper().readValue(
                    "{\"page\":1,\"results\":[{\"id\":577922,\"title\":\"Tenet\",\"poster_path\":\"/k68nPLbIST6NP96JmTxmZijEvCA.jpg\",\"release_date\":\"2020-07-15\"," +
                            "\"a_field_missing_from_the_reference\":true}],\"total_pages\":1,\"total_results\":1}",
                    SearchMovie200Response.class
            ).getResults().get(0));

            assertEquals("577922", movie.getId());
            assertEquals("Tenet", movie.getTitle());
            assertEquals("https://image.tmdb.org/t/p/w154/k68nPLbIST6NP96JmTxmZijEvCA.jpg", movie.getImageUrl());
            assertEquals(FuzzyDate.parse("2020-07-15"), movie.getReleaseDate());
            assertNull(movie.getProductionStatus());
        }


        @Test
        public void emptyReleaseDateIsNull() {
            Movie movie = TmdbMapper.toMovie(JSON.getMapper().readValue("{\"results\":[{\"id\":1,\"release_date\":\"\"}]}", SearchMovie200Response.class).getResults().get(0));
            assertNull(movie.getReleaseDate());
        }

    }


    @Nested
    class SearchShow {

        @Test
        public void mapsResult() {
            Show show = TmdbMapper.toShow(JSON.getMapper().readValue(
                    "{\"page\":1,\"results\":[{\"id\":1399,\"name\":\"Game of Thrones\",\"poster_path\":\"/u3bZgnGQ9T01sWNhyveQz0wH0Hl.jpg\",\"first_air_date\":\"2011-04-17\"}]}",
                    SearchTv200Response.class
            ).getResults().get(0));

            assertEquals("1399", show.getId());
            assertEquals("Game of Thrones", show.getTitle());
            assertEquals("https://image.tmdb.org/t/p/w154/u3bZgnGQ9T01sWNhyveQz0wH0Hl.jpg", show.getImageUrl());
            assertEquals(FuzzyDate.parse("2011-04-17"), show.getReleaseDate());
        }

    }


    @Nested
    class CoverUrl {

        @Test
        public void posterPathIsAppended() {
            assertEquals("https://image.tmdb.org/t/p/w154/poster.jpg", TmdbMapper.coverUrl("/poster.jpg"));
        }


        @Test
        public void noPosterHasNoCover() {
            assertNull(TmdbMapper.coverUrl(null));
        }

    }


    @Nested
    class ToReleaseType {

        @Test
        public void premiere() {
            assertEquals(PREMIERE, TmdbMapper.toReleaseType(1));
        }


        @Test
        public void theatricalLimited() {
            assertEquals(THEATRICAL_LIMITED, TmdbMapper.toReleaseType(2));
        }


        @Test
        public void theatrical() {
            assertEquals(THEATRICAL, TmdbMapper.toReleaseType(3));
        }


        @Test
        public void digital() {
            assertEquals(DIGITAL, TmdbMapper.toReleaseType(4));
        }


        @Test
        public void physical() {
            assertEquals(PHYSICAL, TmdbMapper.toReleaseType(5));
        }


        @Test
        public void tv() {
            assertEquals(TV, TmdbMapper.toReleaseType(6));
        }


        @Test
        public void unknownIndexIsUnknown() {
            assertEquals(UNKNOWN, TmdbMapper.toReleaseType(7));
        }


        @Test
        public void missingIsUnknown() {
            assertEquals(UNKNOWN, TmdbMapper.toReleaseType(null));
        }

    }

}
