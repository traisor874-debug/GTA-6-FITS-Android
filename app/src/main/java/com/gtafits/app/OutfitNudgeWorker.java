package com.gtafits.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.Random;

public class OutfitNudgeWorker extends Worker {
    private static final String CHANNEL_ID = "gtafits_outfit_nudges";
    private static final String[] MESSAGES = {
        "Tu próximo outfit favorito está esperando. Date una vuelta por GTA 6 FITS.",
        "¿Qué estilo toca hoy? Explora outfits y arma tu próximo look.",
        "Un cambio de look nunca cae mal. ¿Ya viste las combinaciones de GTA FITS?",
        "Modo inspiración: ON. Pásate por GTA 6 FITS y descubre outfits.",
        "Hoy se vale experimentar. Encuentra una combinación que vaya contigo.",
        "¿Team streetwear, elegante o algo fuera de lo común? Hay outfits por explorar.",
        "Tu guardarropa virtual pide novedades. Entra a GTA 6 FITS cuando tengas un rato."
    };

    public OutfitNudgeWorker(Context context, WorkerParameters params) { super(context, params); }

    @Override public Result doWork() {
        Context context = getApplicationContext();
        boolean foreground = context.getSharedPreferences("gtafits_notifications", Context.MODE_PRIVATE)
                .getBoolean("app_foreground", false);
        if (!foreground && (Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Ideas de outfits", NotificationManager.IMPORTANCE_DEFAULT);
                channel.setDescription("Invitaciones ocasionales para descubrir estilos en GTA 6 FITS");
                channel.setShowBadge(false);
                manager.createNotificationChannel(channel);
            }
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pending = PendingIntent.getActivity(context, 410, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            String message = MESSAGES[new Random().nextInt(MESSAGES.length)];
            NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.gtafits_launcher)
                    .setContentTitle("GTA 6 FITS")
                    .setContentText(message)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                    .setContentIntent(pending)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
            manager.notify(410, notification.build());
        }
        NotificationScheduler.scheduleNext(context);
        return Result.success();
    }
}
