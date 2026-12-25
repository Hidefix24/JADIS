package io.github.hidefix24.full;

import com.memoperso.app.Jadis;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDateTime;

public class Widget extends AppWidgetProvider {
    public static final class Compact extends Widget {}
    private static final String TURN = "io.github.hidefix24.full.TURN";

    @Override public void onReceive(Context c, Intent intent) {
        if (!TURN.equals(intent.getAction())) {
            super.onReceive(c, intent);
            return;
        }
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
        if (info == null || !new ComponentName(c, getClass()).equals(info.provider)) return;
        display(c, manager, new int[]{id}, intent.getIntExtra("story", -1));
    }

    @Override public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        display(c, manager, ids, -1);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager manager, int id, Bundle options) {
        onUpdate(c, manager, new int[]{id});
    }

    private void display(Context c, AppWidgetManager manager, int[] ids, int index) {
        LocalDateTime now = LocalDateTime.now();
        int first = Services.first(now.toLocalDate());
        JSONArray stories = MainActivity.stories(c);
        if (index < first || index >= first + 20) {
            int[] detailed = new int[20];
            int count = 0;
            for (int i = first; i < first + 20; i++) {
                JSONObject story = stories.optJSONObject(i);
                if (story != null && (!story.optString("text").isEmpty() || !story.isNull("suite")))
                    detailed[count++] = i;
            }
            int choice = Jadis.widget(-1, 20, now.getHour() * 60 + now.getMinute(), count);
            index = choice < 0 ? detailed[-1 - choice] : first;
        }
        JSONObject story = stories.optJSONObject(index);
        if (story == null) return;
        int year = story.optInt("year");
        String label = story.isNull("year") ? "•" : year < 0 ? -year + " av. J.-C." : String.valueOf(year);
        int age = Jadis.age(year, now.getYear(), 0);
        String since = story.isNull("year") || age < 1 ? "" : " · Il y a " + age + (age == 1 ? " an" : " ans");
        int position = index - first;
        for (int id : ids) {
            boolean compact = this instanceof Compact ||
                    manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY)
                            == AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD;
            RemoteViews view = new RemoteViews(c.getPackageName(), compact ? R.layout.widget_compact : R.layout.widget_memo);
            view.setTextViewText(R.id.widget_titre, story.optString("title"));
            view.setOnClickPendingIntent(R.id.widget_racine, Services.open(c, index));
            if (!compact) {
                view.setTextViewText(R.id.widget_annee, label + since);
                view.setTextViewText(R.id.widget_texte, story.optString("text"));
            }
            view.setTextViewText(R.id.position_histoire, (compact ? label + " · " : "") + (position + 1) + " sur 20");
            arrow(c, view, id, R.id.precedent, first + Jadis.turn(position, -1, 20));
            arrow(c, view, id, R.id.suivant, first + Jadis.turn(position, 1, 20));
            manager.updateAppWidget(id, view);
        }
    }

    private void arrow(Context c, RemoteViews view, int id, int button, int next) {
        Intent intent = new Intent(c, getClass()).setAction(TURN)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("story", next);
        view.setOnClickPendingIntent(button, PendingIntent.getBroadcast(c, 2 * id + (button == R.id.suivant ? 1 : 0),
                intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }
}
