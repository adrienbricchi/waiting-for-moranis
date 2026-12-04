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

package org.adrienbricchi.waitingformoranis.utils;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public final class BackgroundExecutor {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());


    private BackgroundExecutor() {}


    public static void execute(@NonNull Runnable task) {
        EXECUTOR.execute(task);
    }


    /**
     * Skipped once the owner is destroyed, as a background task may outlive the fragment that started it.
     */
    public static void postToMain(@NonNull LifecycleOwner owner, @NonNull Runnable task) {
        MAIN_HANDLER.post(() -> {
            if (owner.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.CREATED)) {
                task.run();
            }
        });
    }

}
