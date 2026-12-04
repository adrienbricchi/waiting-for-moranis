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

package org.adrienbricchi.waitingformoranis.service.persistence;

import org.adrienbricchi.waitingformoranis.models.FuzzyDate;
import org.adrienbricchi.waitingformoranis.models.Release;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Set;

import static java.util.Arrays.asList;
import static java.util.Locale.FRANCE;
import static java.util.Locale.US;
import static org.adrienbricchi.waitingformoranis.models.Release.Type.DIGITAL;
import static org.adrienbricchi.waitingformoranis.models.Release.Type.THEATRICAL;
import static org.adrienbricchi.waitingformoranis.utils.ReleaseUtils.countryLocale;
import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * Pins the JSON strings already stored in users' databases, as written by Jackson 2, which wrote locales as {@code _US} where Jackson 3 writes {@code und-US}.
 */
public class CustomTypeConvertersTest {

    private final CustomTypeConverters converters = new CustomTypeConverters();


    @Test
    public void readsStoredReleases() {
        String stored = "[{\"type\":\"THEATRICAL\",\"date\":\"2027-03-04\",\"country\":\"en_US\",\"description\":null},"
                        + "{\"type\":\"DIGITAL\",\"date\":\"2028\",\"country\":\"fr_FR\",\"description\":\"VOD\"}]";

        assertEquals(
                asList(
                        new Release(THEATRICAL, FuzzyDate.parse("2027-03-04"), US, null),
                        new Release(DIGITAL, FuzzyDate.parse("2028"), FRANCE, "VOD")
                ),
                converters.fromReleaseDateString(stored)
        );
    }


    @Test
    public void readsStoredCountryOnlyLocales() {
        assertEquals(Set.of(countryLocale("US"), countryLocale("FR")), converters.fromLocaleString("[\"_US\",\"_FR\"]"));
    }


    @Test
    public void readsCountryOnlyLocalesAsLanguageTags() {
        assertEquals(Set.of(countryLocale("US")), converters.fromLocaleString("[\"und-US\"]"));
    }


    @Test
    public void localeWritesStayReadable() {
        Set<Locale> locales = Set.of(countryLocale("US"), FRANCE);

        assertEquals(locales, converters.fromLocaleString(converters.fromLocaleList(locales)));
    }


    @Test
    public void releaseWritesStayReadable() {
        Release release = new Release(THEATRICAL, FuzzyDate.parse("2027-03"), countryLocale("US"), null);

        assertEquals(asList(release), converters.fromReleaseDateString(converters.fromReleaseDateMap(asList(release))));
    }

}
