package com.erickcesar.trackvibe;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.util.Base64;
import android.view.WindowManager;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/**
 * Notificação ao vivo do percurso (tela bloqueada), no estilo "tocando agora".
 * Reaproveita a notificação do serviço de GPS em segundo plano (mesmo id 28351 e mesmo canal),
 * então aparece uma notificação só, com cronômetro nativo, distância, progresso, foto e Pausar/Retomar.
 */
@CapacitorPlugin(
    name = "TrackNotify",
    permissions = { @Permission(strings = { Manifest.permission.POST_NOTIFICATIONS }, alias = "notifications") }
)
public class TrackNotifyPlugin extends Plugin {
    private static final int NOTIF_ID = 28351; // id usado pelo serviço do background-geolocation
    private static final String CHANNEL = "com.equimaps.capacitor_background_geolocation";
    private static final String ACTION = "com.erickcesar.trackvibe.NOTIF_ACTION";
    private Bitmap avatar;
    private BroadcastReceiver receiver;

    @Override
    public void load() {
        ensureChannel();
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                JSObject o = new JSObject();
                o.put("action", i.getStringExtra("a"));
                notifyListeners("action", o, true);
            }
        };
        IntentFilter f = new IntentFilter(ACTION);
        if (Build.VERSION.SDK_INT >= 33) {
            getContext().registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            getContext().registerReceiver(receiver, f);
        }
    }

    @Override
    protected void handleOnDestroy() {
        try { getContext().unregisterReceiver(receiver); } catch (Exception ignore) {}
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager m = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (m.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "Percurso em andamento", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setSound(null, null);
                ch.enableVibration(false);
                ch.enableLights(false);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                m.createNotificationChannel(ch);
            }
        }
    }

    private int smallIcon() {
        Context ctx = getContext();
        int id = ctx.getResources().getIdentifier("ic_stat_trackvibe", "drawable", ctx.getPackageName());
        return id != 0 ? id : ctx.getApplicationInfo().icon;
    }

    private static Bitmap circle(Bitmap src) {
        int s = Math.min(src.getWidth(), src.getHeight());
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawCircle(s / 2f, s / 2f, s / 2f, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        int x = (src.getWidth() - s) / 2, y = (src.getHeight() - s) / 2;
        c.drawBitmap(src, new Rect(x, y, x + s, y + s), new Rect(0, 0, s, s), p);
        return out;
    }

    @PluginMethod
    public void setAvatar(PluginCall call) {
        try {
            String d = call.getString("data");
            if (d != null) {
                if (d.contains(",")) d = d.substring(d.indexOf(',') + 1);
                byte[] b = Base64.decode(d, Base64.DEFAULT);
                Bitmap bm = BitmapFactory.decodeByteArray(b, 0, b.length);
                if (bm != null) avatar = circle(bm);
            }
        } catch (Exception ignore) {}
        call.resolve();
    }

    @PluginMethod
    public void update(PluginCall call) {
        Context ctx = getContext();
        ensureChannel();
        String title = call.getString("title", "TrackVibe");
        String text = call.getString("text", "");
        String sub = call.getString("sub", null);
        boolean paused = Boolean.TRUE.equals(call.getBoolean("paused", false));
        Long base = call.getLong("base");
        Integer prog = call.getInt("progress", -1);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(ctx, CHANNEL) : new Notification.Builder(ctx);
        b.setContentTitle(title)
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setSmallIcon(smallIcon())
            .setColor(0xFF0E2A47);
        if (sub != null) b.setSubText(sub);
        if (!paused && base != null) {
            b.setWhen(base).setUsesChronometer(true).setShowWhen(true);
        } else {
            b.setShowWhen(false);
        }
        if (prog != null && prog >= 0) b.setProgress(1000, Math.min(1000, prog), false);
        if (avatar != null) b.setLargeIcon(avatar);
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);

        Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (launch != null) {
            launch.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            b.setContentIntent(PendingIntent.getActivity(ctx, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        Intent act = new Intent(ACTION).setPackage(ctx.getPackageName()).putExtra("a", "toggle");
        PendingIntent pa = PendingIntent.getBroadcast(ctx, 1, act, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        b.addAction(new Notification.Action.Builder(Icon.createWithResource(ctx, smallIcon()), paused ? "Retomar" : "Pausar", pa).build());

        NotificationManager m = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        try { m.notify(NOTIF_ID, b.build()); } catch (Exception ignore) {}
        call.resolve();
    }

    /** Mantém a tela acesa (como apps de navegação) enquanto o percurso estiver em andamento. */
    @PluginMethod
    public void keepAwake(PluginCall call) {
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        if (getActivity() == null) { call.resolve(); return; }
        getActivity().runOnUiThread(() -> {
            if (on) getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            call.resolve();
        });
    }

    @PluginMethod
    public void requestPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT < 33 || getPermissionState("notifications") == PermissionState.GRANTED) {
            JSObject r = new JSObject();
            r.put("granted", true);
            call.resolve(r);
            return;
        }
        requestPermissionForAlias("notifications", call, "notifCallback");
    }

    @PermissionCallback
    private void notifCallback(PluginCall call) {
        JSObject r = new JSObject();
        r.put("granted", getPermissionState("notifications") == PermissionState.GRANTED);
        call.resolve(r);
    }
}
