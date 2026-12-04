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

package android.text.format;

import com.ibm.icu.text.DateTimePatternGenerator;

import java.util.Locale;


/**
 * Delegates to ICU4J, as the Android implementation does through its bundled {@code android.icu} copy.
 */
@SuppressWarnings("unused")
public class DateFormat {


    public static String getBestDateTimePattern(Locale locale, String skeleton) {
        return DateTimePatternGenerator.getInstance(locale).getBestPattern(skeleton);
    }

}
