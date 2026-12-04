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

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;


public class TmdbErrorTest {

    @SuppressWarnings("FieldCanBeLocal")
    private static final String TMDB_ERROR_FULL_EXAMPLE = "" +
            "{" +
            "  \"success\":false," +
            "  \"status_code\":34," +
            "  \"status_message\":\"The resource you requested could not be found.\"" +
            "}";


    @Test
    public void parse() {

        TmdbError error = new ObjectMapper().readValue(TMDB_ERROR_FULL_EXAMPLE, TmdbError.class);

        assertFalse(error.isSuccess());
        assertEquals(34, error.getStatusCode());
        assertEquals("The resource you requested could not be found.", error.getStatusMessage());
    }

}