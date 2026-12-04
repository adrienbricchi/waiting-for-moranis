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

import android.text.TextUtils;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.adrienbricchi.waitingformoranis.models.FuzzyDate;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.Year;
import java.time.format.DateTimeParseException;


/**
 * TMDB only stores full dates, contributors enter a year-only announcement as January 1st.
 */
class TmdbDates {

    private static final MonthDay YEAR_PLACEHOLDER = MonthDay.of(1, 1);
    private static final int PLACEHOLDER_HORIZON_MONTHS = 6;


    /**
     * @param date either {@code 2028-01-01} or {@code 2028-01-01T00:00:00.000Z}, the latter being a UTC day.
     * @return null on a blank or unparseable value, as TMDB sends an empty string for unknown dates.
     */
    static @Nullable FuzzyDate parse(@Nullable String date) {
        return parse(date, LocalDate.now());
    }


    static @Nullable FuzzyDate parse(@Nullable String date, @NonNull LocalDate today) {

        if (TextUtils.isEmpty(date)) {
            return null;
        }

        try {
            LocalDate localDate = date.contains("T") ? OffsetDateTime.parse(date).toLocalDate() : LocalDate.parse(date);
            boolean isYearPlaceholder = YEAR_PLACEHOLDER.equals(MonthDay.from(localDate)) && localDate.isAfter(today.plusMonths(PLACEHOLDER_HORIZON_MONTHS));
            return isYearPlaceholder ? FuzzyDate.of(Year.from(localDate)) : FuzzyDate.of(localDate);
        }
        catch (DateTimeParseException e) {
            return null;
        }
    }

}
