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

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.themoviedb.client.ApiException;

import java.util.Map;

import static org.adrienbricchi.waitingformoranis.service.tmdb.TmdbService.isRecentlyRefreshed;
import static org.adrienbricchi.waitingformoranis.service.tmdb.TmdbService.isResourceNotFound;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


public class TmdbServiceTest {


    @Nested
    class IsRecentlyRefreshed {

        private static final long LAST_REQUEST = 1_800_000_000_000L;
        private static final long THIRTY_MINUTES = 30 * 60 * 1000L;


        @Test
        public void neverRequestedIsNotRecent() {
            assertFalse(isRecentlyRefreshed(null, LAST_REQUEST));
        }


        @Test
        public void justRequestedIsRecent() {
            assertTrue(isRecentlyRefreshed(LAST_REQUEST, LAST_REQUEST + 1));
        }


        @Test
        public void requestedUnderThirtyMinutesAgoIsRecent() {
            assertTrue(isRecentlyRefreshed(LAST_REQUEST, LAST_REQUEST + THIRTY_MINUTES - 1));
        }


        @Test
        public void requestedThirtyMinutesAgoIsNotRecent() {
            assertFalse(isRecentlyRefreshed(LAST_REQUEST, LAST_REQUEST + THIRTY_MINUTES));
        }


        @Test
        public void requestedHoursAgoIsNotRecent() {
            assertFalse(isRecentlyRefreshed(LAST_REQUEST, LAST_REQUEST + 5 * THIRTY_MINUTES));
        }

    }


    @Nested
    class IsResourceNotFound {

        private static final String RESOURCE_NOT_FOUND_BODY = "" +
                "{" +
                "  \"success\":false," +
                "  \"status_code\":34," +
                "  \"status_message\":\"The resource you requested could not be found.\"" +
                "}";


        @Test
        public void notFoundWithStatusCode34IsNotFound() {
            assertTrue(isResourceNotFound(new ApiException(404, Map.of(), RESOURCE_NOT_FOUND_BODY)));
        }


        @Test
        public void notFoundWithAnotherStatusCodeIsNot() {
            assertFalse(isResourceNotFound(new ApiException(404, Map.of(), "{\"success\":false,\"status_code\":6}")));
        }


        @Test
        public void otherHttpStatusIsNot() {
            assertFalse(isResourceNotFound(new ApiException(401, Map.of(), RESOURCE_NOT_FOUND_BODY)));
        }


        @Test
        public void nonJsonBodyIsNot() {
            assertFalse(isResourceNotFound(new ApiException(404, Map.of(), "<html>Not Found</html>")));
        }


        @Test
        public void emptyBodyIsNot() {
            assertFalse(isResourceNotFound(new ApiException(404, Map.of(), "")));
        }

    }

}
