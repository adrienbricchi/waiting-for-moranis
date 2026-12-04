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

package org.adrienbricchi.waitingformoranis.ui.main.movieList;

import org.adrienbricchi.waitingformoranis.models.Movie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


public class MovieListAdapterTest {

    private MovieListAdapter adapter;


    @BeforeEach
    public void fillAdapter() {
        adapter = new MovieListAdapter();
        adapter.setDataSet(List.of(movie("1", "The Matrix"), movie("2", "The Matrix Revolutions"), movie("3", "Avatar"), movie("4", null)));
    }


    @Test
    public void everyItemIsVisibleWithoutSearch() {
        assertEquals(List.of("1", "2", "3", "4"), adapter.getVisibleIds());
    }


    @Test
    public void searchKeepsMatchingTitlesOnly() {
        adapter.setCurrentSearch("revol");

        assertEquals(List.of("2"), adapter.getVisibleIds());
    }


    @Test
    public void searchIgnoresCase() {
        adapter.setCurrentSearch("MATRIX");

        assertEquals(List.of("1", "2"), adapter.getVisibleIds());
    }


    @Test
    public void clearedSearchShowsEveryItemAgain() {
        adapter.setCurrentSearch("avatar");
        adapter.setCurrentSearch("");

        assertEquals(List.of("1", "2", "3", "4"), adapter.getVisibleIds());
    }


    @Test
    public void idAtPosition() {
        assertEquals("2", adapter.getMovieId(1));
    }


    @Test
    public void idOutsideTheListIsNull() {
        assertNull(adapter.getMovieId(-1));
        assertNull(adapter.getMovieId(4));
    }


    private static Movie movie(String id, String title) {
        Movie movie = new Movie();
        movie.setId(id);
        movie.setTitle(title);
        return movie;
    }

}
