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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


public class TmdbDatesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 4);


    @Test
    public void blankOrInvalidIsNull() {
        assertNull(TmdbDates.parse(null, TODAY));
        assertNull(TmdbDates.parse("", TODAY));
        assertNull(TmdbDates.parse("soon", TODAY));
    }


    @Test
    public void releaseInstantIsItsUtcDay() {
        assertEquals(FuzzyDate.parse("2020-07-17"), TmdbDates.parse("2020-07-17T00:00:00.000Z", TODAY));
    }


    @Nested
    class YearPlaceholder {

        @Test
        public void farJanuaryFirstIsTheYear() {
            assertEquals(FuzzyDate.parse("2028"), TmdbDates.parse("2028-01-01", TODAY));
        }


        @Test
        public void farJanuaryFirstInstantIsTheYear() {
            assertEquals(FuzzyDate.parse("2028"), TmdbDates.parse("2028-01-01T00:00:00.000Z", TODAY));
        }


        @Test
        public void januaryFirstWithinSixMonthsIsExact() {
            assertEquals(FuzzyDate.parse("2027-01-01"), TmdbDates.parse("2027-01-01", TODAY));
        }


        @Test
        public void januaryFirstExactlySixMonthsAwayIsExact() {
            assertEquals(FuzzyDate.parse("2027-01-01"), TmdbDates.parse("2027-01-01", LocalDate.of(2026, 7, 1)));
        }


        @Test
        public void januaryFirstOneDayBeyondSixMonthsIsTheYear() {
            assertEquals(FuzzyDate.parse("2027"), TmdbDates.parse("2027-01-01", LocalDate.of(2026, 6, 30)));
        }


        @Test
        public void pastJanuaryFirstIsExact() {
            assertEquals(FuzzyDate.parse("2020-01-01"), TmdbDates.parse("2020-01-01", TODAY));
        }


        @Test
        public void otherFarDateIsExact() {
            assertEquals(FuzzyDate.parse("2028-01-02"), TmdbDates.parse("2028-01-02", TODAY));
            assertEquals(FuzzyDate.parse("2027-12-31"), TmdbDates.parse("2027-12-31", TODAY));
        }

    }

}
