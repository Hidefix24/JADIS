package io.github.hidefix24.full;

import com.memoperso.app.Jadis;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Services extends BroadcastReceiver {
    private static final String REMINDER = "io.github.hidefix24.full.REMINDER";
    private static final String CHANNEL = "rappel_du_jour";
    private static final String REPO = "Hidefix24/JADIS";
    private static final Pattern APK = Pattern.compile("JadisFull-([1-9][0-9]{0,9})\\.apk");
    private static boolean checking;

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("jadis", Context.MODE_PRIVATE);
    }

    public static void start(Activity a) {
        if (Build.VERSION.SDK_INT >= 33 && !canNotify(a) && !prefs(a).getBoolean("asked", false)) {
            prefs(a).edit().putBoolean("asked", true).apply();
            a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        schedule(a);
        check(a, false);
    }

    private static boolean canNotify(Context c) {
        return Build.VERSION.SDK_INT < 33 ||
                c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    public static int hour(Context c) {
        return prefs(c).getInt("heure_rappel", 8);
    }

    public static void setHour(Context c, int hour) {
        if (hour < -1 || hour > 23) return;
        prefs(c).edit().putInt("heure_rappel", hour).apply();
        schedule(c);
    }

    private static void schedule(Context c) {
        AlarmManager alarms = c.getSystemService(AlarmManager.class);
        PendingIntent alarm = PendingIntent.getBroadcast(c, 0,
                new Intent(c, Services.class).setAction(REMINDER), PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(alarm);
        int hour = hour(c);
        if (hour < 0 || hour > 23) return;
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime next = now.plusDays(Jadis.reminder(hour, now.getHour()))
                .withHour(hour).withMinute(0).withSecond(0).withNano(0);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), alarm);
    }

    static int first(LocalDate day) {
        // Le catalogue réserve vingt entrées au 29 février, même les années ordinaires.
        return Jadis.firstStory(day.getMonthValue(), day.getDayOfMonth(), 7320);
    }

    static PendingIntent open(Context c, int story) {
        Intent launch = new Intent(c, MainActivity.class).putExtra("story", story)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, story, launch, PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context c, Intent intent) {
        schedule(c);
        if (!REMINDER.equals(intent.getAction()) || hour(c) < 0 || !canNotify(c)) return;
        int index = first(LocalDate.now());
        JSONObject story = MainActivity.stories(c).optJSONObject(index);
        if (story == null) return;
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Rappel du matin",
                NotificationManager.IMPORTANCE_DEFAULT));
        String text = story.optString("text");
        manager.notify(1, new Notification.Builder(c, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(story.optString("title")).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open(c, index)).setAutoCancel(true).build());
    }

    private static JSONObject latest() throws IOException, JSONException {
        HttpURLConnection conn = (HttpURLConnection) new URL(
                "https://api.github.com/repos/" + REPO + "/releases/latest").openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", "JadisFull-Android");
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder body = new StringBuilder();
            for (String line; (line = in.readLine()) != null;) body.append(line);
            return new JSONObject(body.toString());
        } finally {
            conn.disconnect();
        }
    }

    public static void check(Activity a, boolean manual) {
        String day = LocalDate.now().toString();
        if (checking || (!manual && day.equals(prefs(a).getString("checked", null)))) return;
        checking = true;
        if (manual) Toast.makeText(a, "Vérification sur GitHub…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                JSONObject release = latest();
                String tag = release.getString("tag_name");
                if (!tag.matches("v[0-9]+(\\.[0-9]+)+")) throw new IOException();
                JSONArray assets = release.getJSONArray("assets");
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    String name = asset.getString("name");
                    Matcher match = APK.matcher(name);
                    if (!match.matches() || !"uploaded".equals(asset.optString("state"))) continue;
                    long code = Long.parseLong(match.group(1));
                    long size = asset.getLong("size");
                    if (code > Integer.MAX_VALUE || size <= 0) continue;
                    long installed = a.getPackageManager().getPackageInfo(a.getPackageName(), 0)
                            .getLongVersionCode();
                    Uri url = Uri.parse("https://github.com/" + REPO + "/releases/download/" + tag + "/" + name);
                    a.runOnUiThread(() -> {
                        checking = false;
                        if (a.isFinishing() || a.isDestroyed()) return;
                        prefs(a).edit().putString("checked", day).apply();
                        if (code > installed) offer(a, url, (size + 999999) / 1000000);
                        else if (manual) Toast.makeText(a, "Jadis Full est à jour.", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }
            } catch (IOException | JSONException | PackageManager.NameNotFoundException ignored) {
                // Une consultation automatique hors ligne reste silencieuse.
            }
            a.runOnUiThread(() -> {
                checking = false;
                if (manual && !a.isDestroyed())
                    Toast.makeText(a, "Version GitHub indisponible. Réessaie plus tard.", Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private static void offer(Activity a, Uri url, long mb) {
        new AlertDialog.Builder(a).setTitle("Mise à jour de Jadis Full")
                .setMessage("Télécharge la nouvelle version depuis GitHub (" + mb +
                        " Mo). Ouvre ensuite le fichier et choisis « Mettre à jour ».")
                .setNegativeButton("Plus tard", null)
                .setPositiveButton("Télécharger", (dialog, button) -> {
                    try {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, url));
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(a, "Aucun navigateur disponible.", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }
}
