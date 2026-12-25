package io.github.hidefix24.full;

import android.app.Activity;
import android.content.*;
import com.memoperso.app.Jadis;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class MainActivity extends Activity {
    static { System.loadLibrary("full"); }
    private native int draw(int action);
    private static volatile JSONArray catalog;
    private SharedPreferences prefs;
    private int[] state = new int[5], quiz = new int[16];
    private final ArrayList<Integer> saved = new ArrayList<>(), recent = new ArrayList<>();
    private LocalDate today;
    private LinearLayout root, body, bar, row, footer;
    private ScrollView scroll;
    private float downX, downY;
    private static final int PAPER=0xFFF2E9DA, SAND=0xFFCDBFA8, GOLD=0xFFE7B65A, PANEL=0xFF271E17;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("d MMMM",Locale.FRENCH);
    private static final DateTimeFormatter MONTH=DateTimeFormatter.ofPattern("MMMM yyyy",Locale.FRENCH);

    static synchronized JSONArray stories(Context context) {
        if (catalog == null) {
            try (InputStream input=context.getAssets().open("anecdotes.json");
                 ByteArrayOutputStream data=new ByteArrayOutputStream()) {
                byte[] block=new byte[32768];
                int n;
                while ((n=input.read(block))!=-1) data.write(block,0,n);
                JSONArray result=new JSONObject(data.toString("UTF-8")).getJSONArray("anecdotes");
                if(result.length()!=7320) throw new JSONException("Catalogue incomplet");
                catalog=result;
            } catch(IOException | JSONException ex) { throw new IllegalStateException("Catalogue illisible",ex); }
        }
        return catalog;
    }

    private JSONObject item(int id) { return catalog.optJSONObject(id); }
    private String field(int id,String name) {
        return item(id).isNull(name) ? "" : item(id).optString(name);
    }
    private LocalDate date(int id) { return LocalDate.ofYearDay(2000,id/20+1); }
    private void startDay() {
        today=LocalDate.now();
        long day=today.toEpochDay(), last=prefs.getLong("last",-1);
        if(last!=day) prefs.edit().putLong("last",day)
            .putInt("streak",Jadis.streak((int)(day-last),prefs.getInt("streak",0))).apply();
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("jadis",0);
        startDay();
        root=column();
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF1A1410,0xFF0E0B09}));
        root.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        if (b!=null) { state=b.getIntArray("state"); quiz=b.getIntArray("quiz"); }
        stories(this);
        for(String id:prefs.getStringSet("fav",Collections.emptySet())) saved.add(Integer.valueOf(id));
        Collections.sort(saved);
        render(b==null?initial(getIntent()):0);
        Services.start(this);
    }

    private int initial(Intent intent) {
        int id=intent.getIntExtra("story",-1);
        return id>=0 && id<7320?20000+id:1;
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render(initial(intent));
    }
    @Override protected void onResume() {
        super.onResume();
        if(!LocalDate.now().equals(today)) { startDay(); render(1); }
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putIntArray("state",state);
        b.putIntArray("quiz",quiz);
    }
    @Override public void onBackPressed() { render(-1); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if(event.getAction()==MotionEvent.ACTION_DOWN) { downX=event.getX(); downY=event.getY(); }
        if(event.getAction()==MotionEvent.ACTION_UP && (state[0]==1 || state[0]==4)) {
            float dx=event.getX()-downX, dy=event.getY()-downY;
            if(Math.abs(dx)>dp(55) && Math.abs(dx)>1.5*Math.abs(dy)) {
                MotionEvent cancel=MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                render(dx<0?7:6);
                return true;
            }
        }
        return super.dispatchTouchEvent(event);
    }

    private void render(int action) {
        int y=scroll==null?0:scroll.getScrollY();
        root.removeAllViews();
        scroll=new ScrollView(this);
        body=column();
        body.setPadding(dp(20),dp(14),dp(20),dp(22));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        footer=horizontal();
        root.addView(footer);
        bar=horizontal();
        bar.setBackgroundColor(0xFF19130F);
        root.addView(bar);
        if(action==5) {
            recent.clear();
            for(Map.Entry<String,?> entry:prefs.getAll().entrySet()) {
                if(!entry.getKey().startsWith("seen.")) continue;
                long days=today.toEpochDay()-(long)entry.getValue();
                int id=Integer.parseInt(entry.getKey().substring(5));
                if(days>=0 && days<7 && item(id).optInt("year")!=0) recent.add(id);
            }
            Collections.shuffle(recent);
        }
        if(draw(action)==0) { finish(); return; }
        if(action==6 || action==7) {
            body.setTranslationX(dp(action==6?-32:32));
            body.animate().translationX(0).setDuration(180).start();
        }
        if(action==8 || action==9 || action>=1000 && action<8320 || action>=30000)
            scroll.post(()->scroll.scrollTo(0,y));
    }

    private int get(int key,int i) {
        switch(key) {
            case 20: return i<recent.size()?recent.get(i):-1;
            case 21: return item(i).optInt("year");
            case 22: return ThreadLocalRandom.current().nextInt(i);
            case 23: return quiz[i];
            case 30: return state[i];
            case 31: return Services.first(today);
            case 32: return today.plusMonths(i).lengthOfMonth();
            case 33: return Services.first(today.plusMonths(state[2]).withDayOfMonth(i));
            case 34: return saved.contains(i)?1:0;
            case 35: return saved.size();
            case 36: return saved.get(i);
            case 37: return !field(i,"suite").isEmpty()?1:field(i,"text").isEmpty()?0:2;
            case 39: return Services.hour(this);
            default: throw new IllegalArgumentException("Lecture "+key);
        }
    }

    private void emit(int kind,int arg,int action,int style,String label) {
        switch(kind) {
            case 1: add(text(label,style)); break;
            case 2:
                TextView b=button(label,action,style);
                if(row==null) add(b); else { b.setTextSize(14); expand(row,b); }
                break;
            case 3:
                String value=field(arg,style==1?"title":style==2 && !field(arg,"suite").isEmpty()?"suite":"text");
                if(!value.isEmpty()) add(text(value,style==1?1:0));
                break;
            case 4:
                LinearLayout header=horizontal();
                String title=(action==0?"":"‹  ")+DATE.format(date(arg));
                TextView h=text(title,2);
                click(h,action);
                expand(header,h);
                TextView streak=text("★  "+prefs.getInt("streak",1)+" j",3);
                streak.setPadding(dp(14),dp(8),dp(14),dp(8));
                streak.setBackground(round(PANEL,24));
                header.addView(streak);
                add(header);
                add(text(label,4));
                break;
            case 5: hero(arg,action,style,label); break;
            case 6:
                TextView prev=button("‹",arg>0?6:0,0);
                prev.setContentDescription("Histoire précédente");
                footer.addView(prev,dp(56),dp(48));
                TextView counter=text((arg+1)+" "+label,3);
                counter.setGravity(Gravity.CENTER);
                expand(footer,counter);
                TextView next=button("›",arg<19?7:0,0);
                next.setContentDescription("Histoire suivante");
                footer.addView(next,dp(56),dp(48));
                break;
            case 7:
                LinearLayout nav=horizontal();
                nav.addView(button("‹",10,0),dp(48),dp(48));
                TextView month=text(MONTH.format(today.plusMonths(arg)),2);
                month.setGravity(Gravity.CENTER);
                expand(nav,month);
                nav.addView(button("›",11,0),dp(48),dp(48));
                add(nav);
                break;
            case 8: row=horizontal(); add(row); break;
            case 9: row=null; break;
            case 10:
                LocalDate day=today.plusMonths(style).withDayOfMonth(arg);
                int first=Services.first(day);
                boolean seen=false;
                for(int j=0;j<20;j++) if(prefs.contains("seen."+(first+j))) {seen=true;break;}
                String dayText=day.format(DateTimeFormatter.ofPattern("dd   EEEE",Locale.FRENCH));
                TextView line=button(dayText+"   ·   "+label+(seen?"   ✓":""),action,day.equals(today)?1:0);
                line.setGravity(Gravity.CENTER_VERTICAL);
                add(line);
                break;
            case 11:
                LinearLayout fav=horizontal();
                ImageView thumb=photo(arg,6);
                fav.addView(thumb,dp(72),dp(72));
                TextView detail=text(DATE.format(date(arg))+"  ·  "+field(arg,"title"),0);
                detail.setPadding(dp(12),dp(8),0,dp(8));
                expand(fav,detail);
                click(fav,action);
                add(fav);
                break;
            case 12:
                TextView tab=button((action==1?"⌂":action==2?"♡":"▦")+"\n"+label,action,style==action?1:0);
                tab.setTextSize(14);
                tab.setSelected(style==action);
                expand(bar,tab);
                break;
            case 23: quiz[action]=arg; break;
            case 30: state[action]=arg; break;
            case 31: prefs.edit().putLong("seen."+arg,today.toEpochDay()).apply(); break;
            case 32:
                if(!saved.remove(Integer.valueOf(arg))) { saved.add(arg); Collections.sort(saved); }
                Set<String> ids=new HashSet<>();
                for(int id:saved) ids.add(Integer.toString(id));
                prefs.edit().putStringSet("fav",ids).apply();
                break;
            case 33: Services.check(this,true); break;
            case 34: Services.setHour(this,arg); break;
            default: throw new IllegalArgumentException("Affichage "+kind);
        }
    }

    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private LinearLayout horizontal() {
        LinearLayout l=new LinearLayout(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private void expand(LinearLayout l,View v) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(dp(2),0,dp(2),0);
        l.addView(v,p);
    }
    private void add(View v) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.bottomMargin=dp(10);
        body.addView(v,p);
    }
    private GradientDrawable round(int color,int corner) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(corner));
        return bg;
    }
    private void click(View v,int action) {
        if(action==0) return;
        v.setFocusable(true);
        v.setOnClickListener(t->render(action));
    }
    private TextView text(String label,int style) {
        TextView t=new TextView(this);
        t.setText(label);
        t.setTextSize(style==1?26:style==2?23:style==3||style==4?14:17);
        t.setTextColor(style==3?GOLD:style==4?SAND:style==5?0xFF92D6A4:style==6?0xFFFFA09C:PAPER);
        if(style==1 || style==2) {
            t.setTypeface(Typeface.SERIF,Typeface.BOLD);
            t.setAccessibilityHeading(true);
        }
        t.setLineSpacing(dp(2),1);
        return t;
    }
    private TextView button(String label,int action,int style) {
        Button t=new Button(this);
        t.setAllCaps(false);
        t.setText(label);
        t.setTextSize(16);
        t.setTextColor(style==1?0xFFFFDA92:PAPER);
        t.setMinWidth(0);
        t.setMinimumWidth(0);
        t.setPadding(dp(6),dp(10),dp(6),dp(10));
        t.setMinHeight(dp(48));
        int color=style==1?0xFF493316:style==5?0xFF2E5B3A:style==6?0xFF652D31:PANEL;
        t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),round(color,18),null));
        if(action==0) t.setEnabled(false);
        click(t,action);
        return t;
    }
    private ImageView photo(int id,int sample) {
        ImageView v=new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setBackground(round(PANEL,18));
        v.setClipToOutline(true);
        String image=field(id,"image");
        if(!image.isEmpty()) {
            try(InputStream stream=getAssets().open("images/"+image)) {
                BitmapFactory.Options opts=new BitmapFactory.Options();
                opts.inSampleSize=sample;
                v.setImageBitmap(BitmapFactory.decodeStream(stream,null,opts));
            } catch(IOException missing) { v.setImageDrawable(null); }
        }
        return v;
    }
    private void hero(int id,int action,int style,String label) {
        FrameLayout card=new FrameLayout(this);
        card.setBackground(round(PANEL,20));
        card.setClipToOutline(true);
        card.addView(photo(id,1),-1,-1);
        card.setMinimumHeight(dp(field(id,"image").isEmpty()?135:218));
        View shade=new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x44000000,0x10000000,0xF5100C08}));
        card.addView(shade,-1,-1);
        TextView domain=text(field(id,"domain").isEmpty()?"Histoire":field(id,"domain"),4);
        domain.setTextColor(PAPER);
        domain.setBackground(round(0xDD14100D,16));
        domain.setPadding(dp(11),dp(5),dp(11),dp(5));
        FrameLayout.LayoutParams tag=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);
        tag.setMargins(dp(12),dp(12),dp(70),0);
        card.addView(domain,tag);
        TextView heart=text(style==1?"♥":"♡",0);
        heart.setGravity(Gravity.CENTER);
        heart.setTextSize(29);
        heart.setTextColor(style==1?0xFFFF8398:PAPER);
        heart.setBackground(round(0xCC14100D,24));
        heart.setContentDescription(label);
        click(heart,action);
        FrameLayout.LayoutParams like=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
        like.setMargins(0,dp(8),dp(8),0);
        card.addView(heart,like);
        int year=item(id).optInt("year");
        int age=Jadis.age(year,today.getYear(),MonthDay.from(date(id)).atYear(today.getYear()).isAfter(today)?1:0);
        LinearLayout line=horizontal();
        TextView y=text(year==0?"•":year<0?(-year)+" av. J.-C.":""+year,1);
        y.setTextSize(year<0?23:37);
        line.addView(y);
        if(age>0 && year!=0) line.addView(text("   Il y a "+age+(age==1?" an":" ans"),3));
        line.setPadding(dp(14),0,dp(14),dp(12));
        card.addView(line,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        add(card);
    }
}
