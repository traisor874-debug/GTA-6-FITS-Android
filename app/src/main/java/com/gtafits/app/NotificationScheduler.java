package com.gtafits.app;

import android.content.Context;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;

public final class NotificationScheduler {
    private static final String WORK_NAME = "gtafits_daily_outfit_nudge";
    private NotificationScheduler() {}

    public static void ensureScheduled(Context context) {
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(WORK_NAME).getWorkInfos();
        scheduleNext(context);
    }

    public static void scheduleNext(Context context) {
        long delayHours = ThreadLocalRandom.current().nextLong(1, 25);
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(OutfitNudgeWorker.class)
                .setInitialDelay(delayHours, TimeUnit.HOURS)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }
}
