package com.nexo.life;

import android.Manifest;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.database.Cursor;
import android.provider.CalendarContract;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    int BG,SURFACE,RAISED,INK,MUTED,ACC,LINE,AMBER;
    boolean oled,detailsOpen;
    void palette(){
        oled=getPreferences(MODE_PRIVATE).getBoolean("oled",false);
        BG=oled?Color.BLACK:Color.WHITE;INK=oled?Color.WHITE:0xff101010;
        SURFACE=oled?0xff101010:0xfff6f6f6;RAISED=oled?0xff242424:0xffe8e8e8;
        LINE=oled?0xff303030:0xffdedede;MUTED=oled?0xffbcbcbc:0xff595959;
        ACC=INK;AMBER=INK;
    }
    void appearance(){
        new SecureBuilder().setTitle("Appearance").setSingleChoiceItems(new String[]{"Paper white","OLED black"},oled?1:0,(dialog,index)->{
            dialog.dismiss();getPreferences(MODE_PRIVATE).edit().putBoolean("oled",index==1).apply();
            recreate();
        }).setNegativeButton("Cancel",null).show();
    }
    TextView display(String label,int size){
        TextView t=text(label,size,INK,false);
        t.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));t.setLetterSpacing(-.035f);return t;
    }
    ImageView sculpture(){
        ImageView v=new ImageView(this);
        v.setImageResource(oled?R.drawable.orbit_chalk:R.drawable.orbit_ink);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setAdjustViewBounds(true);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return v;
    }
    void findNote(){
        LinearLayout p=editor();EditText input=labeled(p,"Search notes, reminders, fixes and plans","Search",query,1);
        Runnable[] click={null};AlertDialog dialog=dialog("Find",p,"Search",click);
        click[0]=()->{query=val(input);dialog.dismiss();tab="Today";refresh();scroll.scrollTo(0,0);};
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setOnEditorActionListener((v,id,e)->{click[0].run();return true;});
        input.requestFocus();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
    void centered(LinearLayout parent,TextView v){v.setGravity(Gravity.CENTER);add(parent,v);}
    class Dial extends View {
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final List<Planner.Event> items=events(data);
        final Rect bounds=new Rect();
        final SimpleDateFormat format=new SimpleDateFormat("HH:mm",Locale.US);
        final Runnable tick=new Runnable(){public void run(){
            removeCallbacks(this);if(!isShown()||locked)return;
            long now=System.currentTimeMillis();setContentDescription("Time "+format.format(now)+". Open plans");
            invalidate();postDelayed(this,60020-now%60000);
        }};
        Dial(){super(MainActivity.this);setOnClickListener(v->switchTab("Ripple"));setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();post(tick);}
        @Override protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
        @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);if(v==VISIBLE)post(tick);else removeCallbacks(tick);}
        float position(long stamp,long start,long end){return dp(9)+(getWidth()-dp(18))*Math.max(0f,Math.min(1f,(stamp-start)/(float)(end-start)));}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();if(w<dp(40))return;
            long now=System.currentTimeMillis();String value=format.format(now);
            pen.setTextAlign(Paint.Align.LEFT);pen.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));
            pen.setTextSize(200);pen.setLetterSpacing(-.035f);pen.setFontFeatureSettings("tnum");
            pen.getTextBounds(value,0,value.length(),bounds);
            float height=h-dp(70),width=Math.min(w*.91f,height*2.45f);
            c.save();c.translate((w-width)/2,dp(4));c.scale(width/bounds.width(),height/bounds.height());c.translate(-bounds.left,-bounds.top);
            pen.setColor(oled?0xff696969:0xff868686);
            c.drawText(value,1,2,pen);
            pen.setShader(new LinearGradient(0,bounds.top,0,bounds.bottom,oled?new int[]{0xffffffff,0xffdbdbdb,0xfffafafa}:new int[]{0xff373737,0xff050505,0xff222222},null,Shader.TileMode.CLAMP));
            c.drawText(value,0,0,pen);pen.setShader(null);c.restore();
            Calendar day=Calendar.getInstance();day.setTimeInMillis(dayStart());long from=day.getTimeInMillis();day.add(Calendar.DATE,1);long until=day.getTimeInMillis();
            float y=h-dp(34);pen.setColor(RAISED);
            c.drawRoundRect(dp(9),y-dp(5),w-dp(9),y+dp(5),dp(5),dp(5),pen);
            pen.setColor(INK);
            for(Planner.Event e:items)if(!e.done&&e.end()>from&&e.start<until){
                float a=position(e.start,from,until),b=position(e.end(),from,until);
                c.drawRoundRect(a,y-dp(5),Math.max(a+dp(2),b),y+dp(5),dp(2),dp(2),pen);
            }
            pen.setColor(BG);for(int i=1;i<24;i++){float x=dp(9)+(w-dp(18))*i/24;c.drawRect(x,y-dp(5),x+dp(1),y+dp(5),pen);}
            float x=position(now,from,until);c.drawCircle(x,y,dp(9),pen);pen.setColor(INK);c.drawCircle(x,y,dp(6),pen);
            pen.setColor(MUTED);pen.setTextSize(dp(11));pen.setLetterSpacing(0);pen.setTypeface(Typeface.MONOSPACE);pen.setTextAlign(Paint.Align.CENTER);
            for(int i=0;i<=4;i++)c.drawText(new String[]{"00","06","12","18","24"}[i],dp(9)+(w-dp(18))*i/4,h-dp(7),pen);
        }
    }
    void changeAlert(JSONObject a,int minutes){
        String id=a.optString("id");
        synchronized(Store.class){
            JSONObject state=Schedule.background(this);
            JSONObject item=state==null?null:Store.find(state,"alerts",id);
            if(item==null||item.optBoolean("read")){toast("Already handled");refresh();return;}
            Store.put(item,"read",minutes==0);Store.put(item,"completed",minutes==0);
            Store.put(item,"snooze",minutes==0?0L:AlertPolicy.snooze(System.currentTimeMillis(),minutes));
            Store.put(item,"posted",true);Schedule.save(this,state);
            boolean any=false;
            for(JSONObject x:Store.list(state,"alerts"))if(!x.optBoolean("read")&&x.optLong("snooze")==0)any=true;
            if(!any)getSystemService(NotificationManager.class).cancel(5010);
            try{Wake.arm(this,Wake.next(state,System.currentTimeMillis(),Watcher.mode(this)!=0),false);}catch(RuntimeException e){RuleJob.error(this);toast("Alarm unavailable. Check When settings.");refresh();return;}
        }
        refresh();toast(minutes==0?"Reminder completed":"Snoozed for "+minutes+" min");
    }
    void snooze(JSONObject a){
        int[] mins={1,5,10,15,30,60};
        new SecureBuilder().setTitle("Remind me again").setItems(new String[]{"1 minute","5 minutes","10 minutes","15 minutes","30 minutes","1 hour"},(d,w)->changeAlert(a,mins[w])).setNegativeButton("Cancel",null).show();
    }
    void alertCard(JSONObject a){
        LinearLayout c=card(body);
        long until=a.optLong("snooze");
        line(c,a.optString("title"),until>0?"Snoozed until "+shortDate(until):shortDate(a.optLong("time"))+(a.optBoolean("posted")?" · Sent to Android":" · In app only"));
        space(c,10);actionRow(c,until>0?"Reschedule":"Snooze",()->snooze(a),"Done",()->changeAlert(a,0));
    }
    @Override protected void onNewIntent(Intent next){
        super.onNewIntent(next);setIntent(next);
        if(!locked&&root!=null)notificationChoice();
    }
    String stamp(long at){
        return new SimpleDateFormat("EEE, MMM d yyyy · HH:mm z",Locale.getDefault()).format(new Date(at));
    }
    void reviewOnce(Once once){
        LinearLayout p=editor();
        EditText name=labeled(p,"Remind me to","Title",once.title,1);
        space(p,12);add(p,display(stamp(once.at),20));space(p,10);
        CheckBox alarm=check(p,"Alert me even when Nexo is closed",false);
        add(p,text("If checked, Android schedules this single alert even with When monitoring off. Otherwise Nexo checks while open or when you return. No continuous service is needed.",14,MUTED,false));
        if(!Wake.exact(this))add(p,text("Alarm access is off. Android may delay delivery.",14,INK,true));
        Runnable[] action={null};
        AlertDialog prompt=dialog("One-time reminder",p,"Save once",action);
        action[0]=()->{
            if(val(name).isEmpty()){name.setError("Enter a title");return;}
            if(once.at<=System.currentTimeMillis()){prompt.dismiss();toast("That time has passed. Enter a new time.");quickReminder();return;}
            JSONObject r=base(null,"rules");
            Store.put(r,"title",val(name));Store.put(r,"onceAt",once.at);
            Store.put(r,"background",alarm.isChecked());Store.put(r,"enabled",true);
            Store.update(this,db->Store.upsert(db,"rules",r));
            prompt.dismiss();RuleJob.evaluate(this);switchTab("When");
            if(alarm.isChecked()&&!RuleJob.allowed(this))enableAlerts();
        };
    }
    String onceStatus(JSONObject r){
        return (r.optLong("last")>0?"Triggered":r.optBoolean("background")?"Scheduled":"In app only")+"  ·  "+stamp(r.optLong("onceAt"));
    }
    void inspectOnce(JSONObject x){new SecureBuilder().setTitle(x.optString("title")).setMessage(onceStatus(x)).setNegativeButton("Close",null).setPositiveButton("Remove",(d,w)->delete("rules",x)).show();}
    void onceCard(JSONObject r){
        LinearLayout c=card(body);line(c,r.optString("title"),onceStatus(r));space(c,8);
        add(c,button(r.optLong("last")>0?"Remove":"Cancel reminder",false,()->delete("rules",r)));
    }
    int focusMode=0;
    void overview(LinearLayout host){
        host.removeAllViews();
        long start=dayStart();
        Calendar end=Calendar.getInstance();end.setTimeInMillis(start);end.add(Calendar.DATE,1);
        ArrayList<JSONObject> plans=new ArrayList<>(),rules=new ArrayList<>(),pins=new ArrayList<>();
        for(JSONObject p:Store.list(data,"plans"))if(!p.optBoolean("done")&&p.optLong("start")<end.getTimeInMillis()&&p.optLong("start")+p.optInt("duration")*60000L>start)plans.add(p);
        for(JSONObject r:Store.list(data,"rules"))if(r.optBoolean("enabled",true)&&(!r.has("onceAt")||r.optLong("last")==0))rules.add(r);
        for(JSONObject m:Store.list(data,"memories"))if(m.optBoolean("pinned"))pins.add(m);
        plans.sort(Comparator.comparingLong(x->x.optLong("start")));
        rules.sort(Comparator.comparingLong(x->x.optLong("onceAt",Long.MAX_VALUE)));
        List<List<JSONObject>> groups=Arrays.asList(plans,rules,pins);
        String[] labels={"Today","Active","Pinned"};
        LinearLayout options=row();add(host,options);
        for(int i=0;i<3;i++){
            final int n=i;
            if(i!=0)options.addView(new View(this),new LinearLayout.LayoutParams(dp(5),1));
            TextView b=button(labels[i]+"  "+groups.get(i).size(),focusMode==i,()->{
                if(focusMode==n)return;
                motion.feedback(host);focusMode=n;overview(host);
            });
            b.setSelected(focusMode==i);b.setPadding(dp(2),dp(8),dp(2),dp(8));
            b.setContentDescription(new String[]{"Today's plans","Active reminders","Pinned notes"}[i]+" "+groups.get(i).size());
            weight(options,b);
        }
        space(host,10);
        List<JSONObject> items=groups.get(focusMode);
        for(int i=0;i<Math.min(items.size(),3);i++){
            JSONObject x=items.get(i);
            String info=focusMode==0?time(x.optLong("start"))+"  ·  "+x.optInt("duration")+" min":focusMode==1?ruleText(x):x.optString("tags");
            resultRow(host,x.optString("title"),info,()->{
                if(focusMode==0)editPlan(x);else if(focusMode==2)editMemory(x,"");else if(x.has("onceAt"))inspectOnce(x);else editRule(x);
            });
        }
        if(items.size()>3)add(host,button("View all",false,()->switchTab(new String[]{"Ripple","When","Recall"}[focusMode])));
        if(items.isEmpty()){String[] help={"No open plans today","No active reminders","Pin a note to keep it here"};
            centered(host,text(help[focusMode],14,MUTED,false));space(host,10);}
        actionRow(host,"+  "+new String[]{"Plan","Rule","Note"}[focusMode],()->{
            if(focusMode==0)editPlan(null);else if(focusMode==1)editRule(null);else editMemory(null,"");
        },"Quick reminder",this::quickReminder);
        space(host,14);
    }
    String ruleText(JSONObject x){
        return x.has("onceAt")?onceStatus(x):DeviceSignals.summary(x)+DeviceSignals.dayLabel(DeviceSignals.days(x))+"  ·  "+displayClock(x.optInt("from"))+" – "+displayClock(x.optInt("until",1439));
    }
    void resultRow(LinearLayout host,String title,String detail,Runnable click){
        LinearLayout r=row();r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(dp(56));
        LinearLayout copy=col();line(copy,title,detail);weight(r,copy);r.addView(text("  ›",23,MUTED,false));
        r.setOnClickListener(v->click.run());motion.press(r);add(host,r);space(host,8);
    }
    void allResults(){
        String[] keys={"memories","rules","fixes","plans"},labels={"Note","Reminder","Fix","Plan"};
        String q=query.trim().toLowerCase(Locale.ROOT);
        List<Runnable> hits=new ArrayList<>();
        for(int i=0;i<keys.length;i++)for(JSONObject x:Store.list(data,keys[i])){
            final int type=i;
            String detail=i==1?ruleText(x):i==3?shortDate(x.optLong("start")):x.optString("tags");
            if(!contains(x,"title","note","tags","steps","symptoms")&&!detail.toLowerCase(Locale.ROOT).contains(q))continue;
            hits.add(()->resultRow(body,x.optString("title"),labels[type]+(detail.isEmpty()?"":"  ·  "+detail),()->{
                if(type==0)editMemory(x,"");else if(type==2)editFix(x);else if(type==3)editPlan(x);
                else if(x.has("onceAt"))inspectOnce(x);
                else editRule(x);
            }));
        }
        if(hits.isEmpty())empty("No matches","Try a title, tag or condition.",null);
        else {section(hits.size()==1?"1 match":hits.size()+" matches","");showHits(hits,0);}
    }
    void showHits(List<Runnable> hits,int from){
        int to=Math.min(from+15,hits.size());
        for(int i=from;i<to;i++)hits.get(i).run();
        if(to<hits.size()){
            TextView more=button("Show more",false,()->{});
            more.setOnClickListener(v->{body.removeView(v);showHits(hits,to);});add(body,more);
        }
    }
    void preferencesMotion(){
        LinearLayout p=editor();
        Spinner animations=condition(p,"Animations",motion.style,"Off","Reduced · fade only","Full · spring");
        Spinner taps=condition(p,"Navigation feedback",motion.haptic,"Off","Light tick","Standard tap");
        add(p,text("Follows Android animation and touch feedback settings. The feel varies by phone.",14,MUTED,false));
        new SecureBuilder().setTitle("Motion & touch").setView(p).setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->{
            motion.style=animations.getSelectedItemPosition();motion.haptic=taps.getSelectedItemPosition();
            getPreferences(MODE_PRIVATE).edit().putInt("motion",motion.style).putInt("touch",motion.haptic).apply();
            motion.feedback(root);motion.enter(scroll,0);
        }).show();
    }
    void resourcesPanel(){
        LinearLayout p=editor();
        long vault=Store.file(this).getBaseFile().length(),schedule=Schedule.file(this).getBaseFile().length();
        line(p,"Encrypted files",android.text.format.Formatter.formatFileSize(this,vault)+" vault  ·  "+android.text.format.Formatter.formatFileSize(this,schedule)+" schedule");
        int photosCount=0;for(JSONObject m:Store.list(data,"memories"))if(!m.optString("photo").isEmpty())photosCount++;
        space(p,12);line(p,"Local content",Store.list(data,"memories").size()+" notes  ·  "+photosCount+" photos  ·  "+Store.list(data,"fixes").size()+" fixes");
        space(p,12);
        int level=getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        boolean saver=getSystemService(PowerManager.class).isPowerSaveMode();
        line(p,"Device battery",(level>=0&&level<=100?level+"%  ·  ":"")+"Battery Saver "+(saver?"on":"off"));
        space(p,12);line(p,"Background activity",new String[]{"Off","Saver","Live"}[Watcher.mode(this)]+"  ·  "+DeviceSignals.names(Watcher.listening));
        space(p,10);add(p,text("These are current settings. For measured battery use, open Android app info and select Battery if available.",14,MUTED,false));
        space(p,10);add(p,button("Android app info",false,()->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())))));
        ScrollView sc=new ScrollView(this);sc.addView(p);
        new SecureBuilder().setTitle("Storage & battery").setView(sc).setPositiveButton("Close",null).show();
    }
    void quickReminder(){
        LinearLayout p=editor();
        EditText sentence=labeled(p,"What should Nexo remember?","Stretch at 7 pm on weekdays","",2);
        sentence.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(240)});
        add(p,text("Try a phrase",13,MUTED,true));space(p,8);
        for(String example:new String[]{"Check laundry in 20 minutes","Call home tomorrow at 9 am","Stretch at 7 pm on weekdays","Sync files when Wi-Fi connects"}){
            add(p,button(example,false,()->{sentence.setText(example);sentence.setSelection(example.length());}));space(p,6);
        }
        add(p,text("Parsed on this device. Use today, tomorrow, once or a delay for one alert. A time alone starts a recurring window through 11:59 pm.",14,MUTED,false));
        Runnable[] confirm={null};
        AlertDialog prompt=dialog("Quick reminder",p,"Review",confirm);
        confirm[0]=()->{
            Once one=Once.parse(val(sentence),System.currentTimeMillis());
            if(one!=null){prompt.dismiss();reviewOnce(one);return;}
            QuickRule result=QuickRule.parse(val(sentence));
            if(result==null){sentence.setError("Use a future time like tomorrow at 9 am, or try an example.");return;}
            JSONObject draft=base(null,"rules");
            Store.put(draft,"title",result.title);Store.put(draft,"from",result.start);
            Store.put(draft,"until",1439);Store.put(draft,"days",result.days);
            Store.put(draft,"wifiMode",result.wifi);Store.put(draft,"powerMode",result.power);
            Store.put(draft,"daily",true);Store.put(draft,"background",true);
            prompt.dismiss();editRule(draft,true);
        };
    }
    void notificationChoice(){
        String action=getIntent().getAction();
        if(Shortcuts.NOTE.equals(action)||Shortcuts.REMIND.equals(action)){
            getIntent().setAction(null);
            if(!hidden.isEmpty())return;
            for(Dialog d:windows)if(d!=null&&d.isShowing()){toast("Finish the open task first");return;}
            if(Shortcuts.NOTE.equals(action))editMemory(null,"");else quickReminder();
            return;
        }
        if(!"com.nexo.life.SNOOZE".equals(action)&&!"com.nexo.life.DONE".equals(action))return;
        getIntent().setAction(null);
        List<JSONObject> available=new ArrayList<>();List<String> names=new ArrayList<>();
        List<JSONObject> a=Store.list(data,"alerts");Collections.reverse(a);
        for(JSONObject x:a)if(!x.optBoolean("read")&&x.optLong("snooze")==0){available.add(x);names.add(x.optString("title")+" · "+shortDate(x.optLong("time")));}
        if(names.isEmpty()){toast("No pending reminders");return;}
        boolean done=action.endsWith(".DONE");
        new SecureBuilder().setTitle(done?"Mark a reminder done":"Choose a reminder to snooze").setItems(names.toArray(new String[0]),(d,i)->{if(done)changeAlert(available.get(i),0);else snooze(available.get(i));}).setNegativeButton("Cancel",null).show();
    }
    void diagnostics(){
        LinearLayout box=card(body);
        line(box,"Delivery checks",RuleJob.allowed(this)?"Android notifications enabled":"Notifications blocked");
        space(box,8);add(box,text("Live listener   ·   "+DeviceSignals.names(Watcher.listening),14,ACC,true));
        for(int k=0;k<2;k++){
            long stamp=k==0?RuleJob.lastSignal:RuleJob.lastScheduled;
            add(box,text((k==0?"Device event":"Alarm or job")+"   ·   "+(stamp==0?"None this session":shortDate(stamp)),13,MUTED,false));
        }
        space(box,8);
        int pending=0;
        for(JSONObject a:Store.list(data,"alerts"))if(Timing.pending(a.optBoolean("read"),a.optBoolean("posted",true),System.currentTimeMillis()-a.optLong("time"))&&a.optLong("snooze")==0)pending++;
        add(box,text("Awaiting notification  ·  "+pending,14,INK,true));
        add(box,text(RuleJob.health(this).getString("postState","No notification attempt recorded"),14,MUTED,false));
        add(box,text("Check times cover this session. Android acceptance does not confirm sound or visibility.",13,MUTED,false));
        space(box,8);add(box,button("Retry & refresh",false,()->{RuleJob.evaluate(this);refresh();}));
        deliveryPanel();
    }
    LinearLayout root,body,nav,header; ScrollView scroll; String tab="Today",query=""; JSONObject data;
    ImageView photoPreview; String[] photoTarget; final int PHOTO=11,EXPORT=13,IMPORT=14;
    final String[] tabs={"Today","Recall","When","Again","Ripple"};
    ImageView icon(int i,int color){ImageView v=new ImageView(this);v.setImageResource(new int[]{R.drawable.today,R.drawable.recall,R.drawable.when_icon,R.drawable.again,R.drawable.ripple,R.drawable.lock,R.drawable.settings}[i]);v.setColorFilter(color);return v;}
    @Override public void onCreate(Bundle s){
      motion.style=getPreferences(MODE_PRIVATE).getInt("motion",2);motion.haptic=getPreferences(MODE_PRIVATE).getInt("touch",2);palette();setTheme(oled?R.style.AppTheme:R.style.PaperTheme);super.onCreate(null);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
      if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
      if(!oled)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
      // Remove any old v1 notification that may have contained a private title.
      if(!getPreferences(MODE_PRIVATE).getBoolean("privacy_upgrade",false)){getSystemService(NotificationManager.class).cancelAll();getPreferences(MODE_PRIVATE).edit().putBoolean("privacy_upgrade",true).apply();}
      RuleJob.schedule(this);
      showLock();
    }
    private boolean locked=true, authenticating, active;
    private final List<Dialog> hidden=new ArrayList<>();
    private final Set<Dialog> windows=Collections.newSetFromMap(new WeakHashMap<Dialog,Boolean>());
    private Runnable afterUnlock;
    private static final int AUTH=82;
    private void showLock(){
      locked=true;timer.removeCallbacks(foregroundDue);stopSample(false);discardPages();motion.pause();
      if(root!=null){root.setVisibility(View.INVISIBLE);if(body!=null)body.removeAllViews();data=null;}
      for(Dialog d:new ArrayList<>(windows))if(d!=null&&d.isShowing()&&!hidden.contains(d)){hidden.add(d);d.hide();}
      LinearLayout cover=col();cover.setBackgroundColor(BG);cover.setGravity(Gravity.CENTER);cover.setPadding(dp(34),0,dp(34),0);
      ImageView mark=sculpture();cover.addView(mark,new LinearLayout.LayoutParams(-1,dp(125)));
      space(cover,20);TextView heading=display("Nexo",40);heading.setGravity(Gravity.CENTER);add(cover,heading);space(cover,8);
      boolean secure=getSystemService(KeyguardManager.class).isDeviceSecure();
      TextView note=text(secure?"Your vault is locked.":"Set a screen lock in Android Settings to open your vault.",15,MUTED,false);note.setGravity(Gravity.CENTER);add(cover,note);space(cover,28);
      add(cover,button(secure?"Unlock Nexo":"Open security settings",true,()->{if(secure)authenticate();else startActivity(new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS));}));
      setContentView(cover);
    }
    @Override protected void onStop(){active=false;if(!locked&&!isFinishing()){hideKeyboard();showLock();}super.onStop();}
    @Override protected void onResume(){super.onResume();active=true;
      if(locked){if(!authenticating)showLock();return;}
      try{if(root!=null){RuleJob.evaluate(this);refresh();}}catch(Exception e){vaultError();}
    }
    @Override protected void onDestroy(){timer.removeCallbacks(foregroundDue);discardPages();photos.shutdownNow();active=false;for(Dialog d:new ArrayList<>(windows))if(d!=null)d.dismiss();super.onDestroy();}
    private void authenticate(){
      if(authenticating||!locked||!active)return;
      authenticating=true;
      try{
        if(Build.VERSION.SDK_INT>=30){modernUnlock();return;}
        Intent prompt=getSystemService(KeyguardManager.class).createConfirmDeviceCredentialIntent("Unlock Nexo","Confirm your screen lock");
        if(prompt==null)throw new IllegalStateException();
        startActivityForResult(prompt,AUTH);
      }catch(Exception e){authenticating=false;toast("Android authentication unavailable");}
    }
    @android.annotation.TargetApi(30)
    private void modernUnlock(){
      new android.hardware.biometrics.BiometricPrompt.Builder(this).setTitle("Unlock Nexo")
        .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG|android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        .build().authenticate(new CancellationSignal(),getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
          @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r){authenticating=false;if(active)unlock();}
          @Override public void onAuthenticationError(int code,CharSequence error){authenticating=false;}
        });
    }
    private void unlock(){
      if(isFinishing()||isDestroyed()||!locked)return;
      locked=false;
      try{
        RuleJob.evaluate(this);
        if(root==null)render();else{setContentView(root);root.setVisibility(View.VISIBLE);refresh();}
        for(Dialog d:hidden)d.show();hidden.clear();
        Runnable action=afterUnlock;afterUnlock=null;if(action!=null)action.run();notificationChoice();
      }catch(Exception e){vaultError();}
    }
    void vaultError(){root=null;body=null;LinearLayout p=col();p.setBackgroundColor(BG);p.setPadding(dp(24),dp(30),dp(24),dp(24));add(p,text("Vault unavailable",27,INK,true));space(p,12);add(p,text("Nexo could not open its protected data. It has not replaced or reset your information. Restart the app and unlock your device first. If it still fails, preserve your existing data and use an encrypted backup if available.",16,MUTED,false));space(p,16);add(p,button("Close Nexo",true,()->finish()));setContentView(p);}
    class SecureBuilder extends AlertDialog.Builder {
      SecureBuilder(){super(MainActivity.this);}
      @Override public AlertDialog create(){AlertDialog d=super.create();windows.add(d);if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);return d;}
      @Override public AlertDialog show(){AlertDialog d=create();d.show();if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);return d;}
    }
    class SecureTimePicker extends TimePickerDialog {
      SecureTimePicker(OnTimeSetListener l,int h,int m,boolean twentyFour){super(MainActivity.this,l,h,m,twentyFour);windows.add(this);if(getWindow()!=null)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
    }
    class SecureDatePicker extends DatePickerDialog {
      SecureDatePicker(OnDateSetListener l,int y,int m,int d){super(MainActivity.this,l,y,m,d);windows.add(this);if(getWindow()!=null)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
    }
    void privateView(View v){v.setSaveEnabled(false);v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);if(Build.VERSION.SDK_INT>=29)v.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);}
    void privateInput(EditText e){e.setImeOptions(e.getImeOptions()|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);privateView(e);e.setFilterTouchesWhenObscured(true);}
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(rad));return d;}
    GradientDrawable bg(int color,int rad,int stroke){GradientDrawable d=bg(color,rad);d.setStroke(dp(1),stroke);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setFontFeatureSettings("kern");if(bold)t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    TextView button(String label,boolean filled,Runnable r){TextView v=text(label,14,filled?BG:ACC,true);v.setGravity(Gravity.CENTER);v.setPadding(dp(12),dp(11),dp(12),dp(11));v.setMinimumHeight(dp(48));v.setBackground(bg(filled?INK:RAISED,15));v.setOnClickListener(w->r.run());v.setContentDescription(label);v.setFilterTouchesWhenObscured(true);motion.press(v);return v;}
    void actionRow(LinearLayout c,String a,Runnable ar,String b,Runnable br){LinearLayout l=row();weight(l,button(a,false,ar));View gap=new View(this);l.addView(gap,new LinearLayout.LayoutParams(dp(8),1));weight(l,button(b,false,br));add(c,l);}
    LinearLayout card(LinearLayout parent){LinearLayout c=col();c.setPadding(dp(16),dp(15),dp(16),dp(15));c.setBackground(bg(SURFACE,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);parent.addView(c,p);return c;}
    void section(String title,String detail){space(body,10);add(body,display(title,23));if(!detail.isEmpty()){space(body,3);add(body,text(detail,13,MUTED,false));}space(body,10);}
    void line(LinearLayout c,String head,String subtitle){add(c,text(head,17,INK,true));if(!subtitle.isEmpty()){space(c,5);TextView t=text(subtitle,14,MUTED,false);t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setMaxLines(5);add(c,t);}}
    void empty(String head,String desc,Runnable action){LinearLayout c=card(body);line(c,head,desc);if(action!=null){space(c,12);add(c,button("Create one",true,action));}}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void save(String key,JSONObject o){Store.update(this,r->Store.upsert(r,key,o));if(key.equals("plans")||key.equals("rules"))RuleJob.evaluate(this);refresh();}
    void delete(String key,JSONObject o){new SecureBuilder().setTitle("Delete "+o.optString("title")+"?").setMessage("This will remove the saved record.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{Store.update(this,r->{Store.delete(r,key,o.optString("id"));if(key.equals("rules")||key.equals("plans"))for(JSONObject a:Store.list(r,"alerts"))if(a.optString(key.equals("rules")?"rule":"plan").equals(o.optString("id")))Store.delete(r,"alerts",a.optString("id"));if(key.equals("plans"))for(JSONObject p:Store.list(r,"plans"))if(p.optString("parent").equals(o.optString("id")))Store.put(p,"parent","");});RuleJob.evaluate(this);refresh();}).show();}
    JSONObject base(JSONObject old,String key){return old==null?Store.obj("id",Store.id(),"created",System.currentTimeMillis()):old;}
    String shortDate(long t){return new SimpleDateFormat("EEE, MMM d · h:mm a",Locale.getDefault()).format(new Date(t));}
    String time(long t){return new SimpleDateFormat("h:mm a",Locale.getDefault()).format(new Date(t));}
    String date(long t){return new SimpleDateFormat("EEEE, MMM d",Locale.getDefault()).format(new Date(t));}
    String clock(int m){return String.format(Locale.US,"%02d:%02d",m/60,m%60);}
    String displayClock(int m){Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,m/60);c.set(Calendar.MINUTE,m%60);return time(c.getTimeInMillis());}
    long dayStart(){Calendar n=Calendar.getInstance();n.set(Calendar.HOUR_OF_DAY,0);n.set(Calendar.MINUTE,0);n.set(Calendar.SECOND,0);n.set(Calendar.MILLISECOND,0);return n.getTimeInMillis();}
    boolean contains(JSONObject o,String...keys){String q=query.toLowerCase(Locale.ROOT).trim();if(q.isEmpty())return true;for(String k:keys)if(o.optString(k).toLowerCase(Locale.ROOT).contains(q))return true;return false;}
    void render(){
      root=col();privateView(root);root.setBackgroundColor(BG);root.setPadding(dp(17),dp(6),dp(17),0);setContentView(root);
      header=row();header.setPadding(0,dp(5),0,dp(10));
      TextView logo=display("NEXO",22);logo.setLetterSpacing(.04f);logo.setOnClickListener(v->switchTab("Today"));weight(header,logo);
      ImageView search=new ImageView(this);search.setImageResource(R.drawable.lookup);search.setColorFilter(INK);search.setPadding(dp(13),dp(13),dp(13),dp(13));search.setContentDescription("Search all four modules");search.setOnClickListener(v->findNote());header.addView(search,new LinearLayout.LayoutParams(dp(48),dp(48)));
      TextView create=button("＋",true,this::capture);create.setTextSize(21);create.setPadding(0,0,0,0);create.setContentDescription("Create new item");header.addView(create,new LinearLayout.LayoutParams(dp(48),dp(48)));
      for(int j=0;j<2;j++){int k=j;View spacer=new View(this);header.addView(spacer,new LinearLayout.LayoutParams(dp(6),1));ImageView ctl=icon(j+5,INK);ctl.setPadding(dp(13),dp(13),dp(13),dp(13));ctl.setBackground(bg(BG,24));ctl.setContentDescription(j==0?"Lock Nexo":"Settings");ctl.setOnClickListener(v->{if(k==0){hideKeyboard();showLock();}else settings();});header.addView(ctl,new LinearLayout.LayoutParams(dp(48),dp(48)));}
      add(root,header);
      scroll=new SwipeScroll();scroll.setOnScrollChangeListener((v,x,y,ox,oy)->motion.moving());scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);body=col();body.setPadding(0,0,0,dp(15));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
      nav=row();nav.setPadding(dp(5),dp(6),dp(5),dp(6));nav.setBackground(bg(BG,0));add(root,nav);refresh();
    }
    @Override public void onBackPressed(){if(!locked&&root!=null&&(!tab.equals("Today")||!query.isEmpty())){switchTab("Today");return;}super.onBackPressed();}
    class SwipeScroll extends ScrollView {
        final int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
        float downX,downY;
        int startX,startY;
        boolean possible,dragging;
        long began;
        SwipeScroll(){super(MainActivity.this);}
        boolean blocked(View v,int x,int y){
            if(v.getVisibility()!=VISIBLE||!v.getGlobalVisibleRect(hitRect)||!hitRect.contains(x,y))return false;
            if(v instanceof EditText||v instanceof CompoundButton||v instanceof SeekBar)return true;
            if(v instanceof ViewGroup){
                ViewGroup g=(ViewGroup)v;
                for(int i=0;i<g.getChildCount();i++)if(blocked(g.getChildAt(i),x,y))return true;
            }
            return false;
        }
        final Rect hitRect=new Rect();
        void resetDrag(){
            dragging=possible=false;
            if(body==null)return;
            body.animate().cancel();
            if(motion.enabled()&&motion.style==2&&!locked)
                body.animate().translationX(0).setDuration(300).setInterpolator(Gesture::spring).start();
            else body.setTranslationX(0);
        }
        @Override public boolean dispatchTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN){
                downX=e.getX();downY=e.getY();began=e.getEventTime();dragging=false;
                startX=(int)e.getRawX();startY=(int)e.getRawY();
                possible=downX>dp(24)&&downX<getWidth()-dp(24);
            }
            if(a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN){
                possible=false;
                if(dragging){resetDrag();return true;}
            }
            float dx=e.getX()-downX,dy=e.getY()-downY;
            if(possible&&!dragging&&a==MotionEvent.ACTION_MOVE){
                if(Math.abs(dy)>slop && Math.abs(dy)>=Math.abs(dx))possible=false;
                if(possible&&Gesture.horizontal(dx,dy,slop)){
                    if(blocked(body,startX,startY)){possible=false;return super.dispatchTouchEvent(e);}
                    MotionEvent cancel=MotionEvent.obtain(e);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
                    dragging=true;body.animate().cancel();
                }
            }
            if(!dragging)return super.dispatchTouchEvent(e);
            int index=Arrays.asList(tabs).indexOf(tab);
            if(a==MotionEvent.ACTION_MOVE&&motion.enabled()&&motion.style==2){
                boolean edge=(index==0&&dx>0)||(index==tabs.length-1&&dx<0);
                body.setTranslationX((float)Math.tanh(dx/getWidth()*2)*(edge?dp(24):dp(90)));
            }
            if(a==MotionEvent.ACTION_UP){
                int dir=Gesture.direction(dx,getWidth(),getResources().getDisplayMetrics().density,e.getEventTime()-began);
                int target=index+dir;
                if(dir==0||target<0||target>=tabs.length||Math.abs(dy)>Math.abs(dx))resetDrag();
                else {
                    dragging=possible=false;body.setTranslationX(0);
                    motion.feedback(this);
                    switchTab(tabs[target]);
                }
            }
            return true;
        }
    }
    final Motion motion=new Motion(this);
    void hideKeyboard(){View v=getCurrentFocus();if(v!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();}}
    static final class Sample implements Window.OnFrameMetricsAvailableListener {
        int total,fast,dropped;
        public synchronized void onFrameMetricsAvailable(Window w,FrameMetrics frame,int missed){
            dropped+=missed;
            long ns=frame.getMetric(FrameMetrics.TOTAL_DURATION);
            if(ns>0){total++;if(ns<=8333333L)fast++;}
        }
        synchronized String result(){
            if(total==0)return "No frames sampled. Try scrolling during the test.";
            return fast+" of "+total+" measured frames ("+Math.round(100f*fast/total)+"%) finished within 8.33 ms. "+dropped+" samples missed. This measures app frame time, not display FPS.";
        }
    }
    final Handler timer=new Handler(Looper.getMainLooper());
    final Runnable finishSample=()->stopSample(true);
    Sample sample;
    HandlerThread worker;
    void motionTest(){
        if(sample!=null){toast("Frame test running");return;}
        float rate=getWindowManager().getDefaultDisplay().getRefreshRate();
        new SecureBuilder().setTitle("Motion test").setMessage("Display reports "+Math.round(rate)+" Hz right now. Nexo requests up to 120 Hz during interaction outside Battery Saver. Android chooses the actual rate.\n\nScroll and change tabs for 10 seconds. Timing counts stay in memory and are discarded after the test.").setNegativeButton("Cancel",null).setPositiveButton("Start",(d,w)->{
            worker=new HandlerThread("FrameTime");worker.start();sample=new Sample();
            getWindow().addOnFrameMetricsAvailableListener(sample,new Handler(worker.getLooper()));
            timer.postDelayed(finishSample,10000);
            toast("Scroll and switch tabs now");
        }).show();
    }
    void stopSample(boolean report){
        if(sample==null)return;
        timer.removeCallbacks(finishSample);
        getWindow().removeOnFrameMetricsAvailableListener(sample);
        worker.quitSafely();worker=null;
        String message=sample.result();sample=null;
        if(report&&!locked&&active&&!isFinishing())new SecureBuilder().setTitle("Frame time · 10 seconds").setMessage(message).setPositiveButton("Close",null).show();
    }
    final Map<String,LinearLayout> pages=new HashMap<>();
    final java.util.concurrent.ThreadPoolExecutor photos=new java.util.concurrent.ThreadPoolExecutor(
        1,1,10,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
    long loaded=-1;
    volatile long epoch;
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        if(!locked)motion.touch(event.getActionMasked());
        return super.dispatchTouchEvent(event);
    }
    @Override protected void onPause(){timer.removeCallbacks(foregroundDue);motion.pause();if(scroll instanceof SwipeScroll&&((SwipeScroll)scroll).dragging)((SwipeScroll)scroll).resetDrag();stopSample(false);super.onPause();}
    void discardPages(){pages.clear();epoch++;photos.getQueue().clear();}
    void thumbnail(ImageView view,String pic){
        final long token=epoch;
        photos.execute(()->{
            if(token!=epoch)return;
            try{
                byte[] bytes=android.util.Base64.decode(pic,0);
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                options.inSampleSize=1;
                while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>768)options.inSampleSize*=2;
                options.inJustDecodeBounds=false;
                Bitmap image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                if(image==null||token!=epoch)return;
                image.prepareToDraw();
                runOnUiThread(()->{if(!locked&&token==epoch)view.setImageBitmap(image);});
            }catch(IllegalArgumentException ignored){}
        });
    }
    void switchTab(String t){
        int dir=Integer.compare(Arrays.asList(tabs).indexOf(t),Arrays.asList(tabs).indexOf(tab));
        tab=t;query="";hideKeyboard();
        if(loaded!=Schedule.generation||data==null)refresh();else drawPage();
        if(scroll.getChildCount()>0)scroll.fling(0);
        scroll.scrollTo(0,0);
        motion.enter(scroll,dir*dp(14));
    }
    // One foreground callback for the earliest alert. No polling or CPU wake lock.
    final Runnable foregroundDue=()->{
        if(locked||!active||isFinishing()||isDestroyed())return;
        try{
            RuleJob.evaluate(this);
            refresh();
        }catch(RuntimeException ex){RuleJob.error(this);toast("Reminder check failed. Reopen Nexo to retry.");}
    };
    void scheduleForeground(){
        timer.removeCallbacks(foregroundDue);
        if(locked||!active||data==null)return;
        long next=Long.MAX_VALUE;
        for(JSONObject x:Store.list(data,"rules")){
            long at=x.optLong("onceAt");
            if(at>0&&x.optBoolean("enabled",true)&&x.optLong("last")==0)next=Math.min(next,at);
        }
        if(next!=Long.MAX_VALUE)timer.postDelayed(foregroundDue,Math.max(50,next-System.currentTimeMillis()));
    }
    void refresh(){
        if(body==null)return;
        loaded=Schedule.generation;
        data=Store.read(this);scheduleForeground();discardPages();drawPage();
    }
    void drawPage(){
        scroll.removeAllViews();
        body=pages.get(tab);
        boolean hit=body!=null;
        if(hit&&body.getTag() instanceof EditText)((EditText)body.getTag()).setText("");
        if(!hit){
            body=col();body.setPadding(0,0,0,dp(15));
            if(query.isEmpty()&&!tab.equals("Today")&&!tab.equals("When"))pages.put(tab,body);
        }
        scroll.addView(body);
        for(int i=0;i<tabs.length;i++){
            final String t=tabs[i];
            if(i<nav.getChildCount()){
                LinearLayout existing=(LinearLayout)nav.getChildAt(i);
                boolean selected=tab.equals(t);
                if(existing.isSelected()!=selected){
                    existing.setSelected(selected);
                    existing.setBackground(selected?bg(INK,16):null);
                    ((ImageView)existing.getChildAt(0)).setColorFilter(selected?BG:MUTED);
                    ((TextView)existing.getChildAt(existing.getChildCount()-1)).setTextColor(selected?BG:MUTED);
                }
                continue;
            }
            LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setPadding(dp(1),dp(5),dp(1),dp(4));boolean active=tab.equals(t);if(active)tile.setBackground(bg(INK,16));ImageView ic=icon(i,active?BG:MUTED);tile.addView(ic,new LinearLayout.LayoutParams(dp(23),dp(23)));space(tile,4);String destination=new String[]{"Today","Notes","When","Fixes","Plans"}[i];TextView label=text(destination,12,active?BG:MUTED,true);label.setGravity(Gravity.CENTER);add(tile,label);tile.setContentDescription(destination+" tab");tile.setSelected(active);motion.press(tile);tile.setOnClickListener(v->{if(!tab.equals(t))motion.feedback(v);switchTab(t);});weight(nav,tile);}
      if(hit)return;
      if(tab.equals("Today"))today();else if(tab.equals("Recall"))memories();else if(tab.equals("When"))rules();else if(tab.equals("Again"))fixes();else plans();
    }
    void intro(String title,String subtitle){
        int i=Math.max(0,Arrays.asList(tabs).indexOf(tab)-1);
        int[] images=oled?new int[]{R.drawable.module_1_chalk,R.drawable.module_2_chalk,R.drawable.module_3_chalk,R.drawable.module_4_chalk}:new int[]{R.drawable.module_1_ink,R.drawable.module_2_ink,R.drawable.module_3_ink,R.drawable.module_4_ink};
        LinearLayout head=row(),copy=col();
        add(copy,display(title,40));
        List<JSONObject> entries=Store.list(data,new String[]{"memories","rules","fixes","plans"}[i]);
        int n=0;
        for(JSONObject item:entries)if(i==1?item.optBoolean("enabled",true)&&(!item.has("onceAt")||item.optLong("last")==0):i!=3||!item.optBoolean("done"))n++;
        String caption=i==0?(n==1?"note":"notes"):i==1?(n==1?"active rule":"active rules"):i==2?(n==1?"saved fix":"saved fixes"):(n==1?"open plan":"open plans");
        add(copy,text(n+" "+caption,14,MUTED,false));weight(head,copy);
        ImageView art=new ImageView(this);art.setImageResource(images[i]);art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size=dp(getResources().getConfiguration().screenHeightDp<640?72:104);
        head.addView(art,new LinearLayout.LayoutParams(size,size));add(body,head);space(body,12);
    }
    void searchBar(String hint,Runnable search){LinearLayout l=row();EditText in=field(hint,query,1);body.setTag(in);in.setSingleLine(true);in.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);weight(l,in);View gap=new View(this);l.addView(gap,new LinearLayout.LayoutParams(dp(8),1));l.addView(button("Search",true,()->{query=in.getText().toString();hideKeyboard();search.run();}),new LinearLayout.LayoutParams(-2,-2));in.setOnEditorActionListener((v,id,event)->{query=in.getText().toString();hideKeyboard();search.run();return true;});add(body,l);space(body,12);}
    void capture(){String[] options={"Save a memory","Create a conditional reminder","Record a solution","Add a plan"};new SecureBuilder().setTitle("Create").setItems(options,(d,w)->{if(w==0)editMemory(null,"");if(w==1)editRule(null);if(w==2)editFix(null);if(w==3)editPlan(null);}).show();}
    List<Planner.Event> events(JSONObject d){List<Planner.Event> result=new ArrayList<>();for(JSONObject p:Store.list(d,"plans"))result.add(new Planner.Event(p.optString("id"),p.optString("title"),p.optString("parent"),p.optLong("start"),p.optInt("duration",30),p.optBoolean("done")));return result;}
    void today(){
      long now=System.currentTimeMillis();
      TextView dateLabel=text(date(now).toUpperCase(Locale.getDefault()),12,MUTED,true);dateLabel.setLetterSpacing(.12f);centered(body,dateLabel);space(body,6);
      if(!query.trim().isEmpty()){
        add(body,display("Search results",30));searchBar("Search everything",this::refresh);
        allResults();
        add(body,button("Clear search",false,()->switchTab("Today")));return;
      }
      List<JSONObject> all=Store.list(data,"plans");all.sort(Comparator.comparingLong(x->x.optLong("start")));
      JSONObject next=null;
      for(JSONObject p:all)if(!p.optBoolean("done")&&p.optLong("start")+p.optInt("duration")*60000L>now){next=p;break;}
      int screen=getResources().getConfiguration().screenHeightDp;
      int art=Math.min(138,Math.max(68,screen/6));
      LinearLayout hero=col();hero.setGravity(Gravity.CENTER);add(body,hero);
      ImageView emblem=sculpture();
      if(motion.enabled()&&motion.style==2){
          emblem.setTranslationY(dp(12));emblem.setScaleX(.93f);emblem.setScaleY(.93f);
          emblem.animate().translationY(0).scaleX(1).scaleY(1).setDuration(460).setInterpolator(Gesture::spring).start();
      }
      hero.addView(emblem,new LinearLayout.LayoutParams(-1,dp(art)));
      space(hero,4);hero.addView(new Dial(),new LinearLayout.LayoutParams(-1,dp(Math.min(185,Math.max(128,screen/5)))));
      space(hero,13);
      TextView state=text(next==null?"NO UPCOMING PLANS":next.optLong("start")<=now?"IN PROGRESS":"UP NEXT",12,MUTED,true);state.setLetterSpacing(.13f);centered(hero,state);
      space(hero,4);
      TextView title=display(next==null?"Add a plan  +":next.optString("title"),25);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);centered(hero,title);
      if(next!=null){space(hero,3);centered(hero,text(shortDate(next.optLong("start"))+"  ·  "+next.optInt("duration")+" min",14,MUTED,false));}
      boolean emptyPlan=next==null;hero.setOnClickListener(v->{if(emptyPlan)editPlan(null);else switchTab("Ripple");});
      space(body,16);LinearLayout overviewBox=col();add(body,overviewBox);overview(overviewBox);
      List<JSONObject> alerts=Store.list(data,"alerts");Collections.reverse(alerts);int shown=0;
      for(JSONObject a:alerts)if(!a.optBoolean("read")&&a.optLong("snooze")==0){
        if(shown++==0)section("Reminders","");
        if(shown<=3)alertCard(a);
      }
      if(shown>3)add(body,button("All reminders ("+shown+")",false,()->switchTab("When")));
      int later=0;
      for(JSONObject a:alerts)if(!a.optBoolean("read")&&a.optLong("snooze")>0){
        if(later++==0)section("Snoozed","");
        if(later<=2)alertCard(a);
      }
      if(Watcher.mode(this)==0&&Store.list(data,"rules").stream().anyMatch(x->!x.has("onceAt")&&x.optBoolean("enabled",true)&&x.optBoolean("background",true))){add(body,button("When background checks off  ·  Set up",false,()->switchTab("When")));space(body,10);}if((!Store.list(data,"rules").isEmpty()||!all.isEmpty())&&!RuleJob.allowed(this)){add(body,button("Notifications off  ·  Review settings",false,()->{detailsOpen=true;switchTab("When");}));space(body,10);}
      Set<String> used=new HashSet<>();
      if(next!=null){
        String context=next.optString("title")+" "+next.optString("note");
        for(String k:new String[]{"memories","fixes"})for(JSONObject item:Store.list(data,k)){
          if(used.size()>=3||!contextMatch(context,item.optString("title")+" "+item.optString("tags")))continue;
          if(used.isEmpty())section("Related to your plan","");
          used.add(item.optString("id"));if(k.equals("memories"))memoryCard(item);else fixCard(item);
        }
      }
      int pinned=0;
      for(JSONObject m:Store.list(data,"memories"))if(m.optBoolean("pinned")&&!used.contains(m.optString("id"))&&pinned<4){
        if(pinned++==0)section("Pinned","");memoryCard(m);
      }
      if(!all.isEmpty()){
        Calendar cal=Calendar.getInstance();cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);cal.set(Calendar.HOUR_OF_DAY,8);long start=Math.max(now,cal.getTimeInMillis());cal.set(Calendar.HOUR_OF_DAY,22);long end=cal.getTimeInMillis();int gaps=0;
        if(start<end)for(long[] g:Planner.gaps(events(data),start,end))if(g[1]-g[0]>=15*60000L&&gaps<3){
          if(gaps++==0)section("Free time","Until 10 PM");
          LinearLayout c=card(body);LinearLayout r=row();weight(r,text(time(g[0])+" – "+time(g[1]),15,INK,true));r.addView(text((g[1]-g[0])/60000+" min",13,ACC,true));add(c,r);
        }
      }
    }
    void batch(List<JSONObject> items,int offset,boolean notes){
        int end=Math.min(items.size(),offset+12);
        for(int i=offset;i<end;i++){
            if(notes)memoryCard(items.get(i));else fixCard(items.get(i));
        }
        if(end<items.size()){
            TextView more=button("Show more  ·  "+(items.size()-end)+" left",false,()->{});
            more.setOnClickListener(v->{body.removeView(v);batch(items,end,notes);});
            add(body,more);
        }
    }
    void memories(){intro("Notes","Recall");add(body,button("+ New memory",true,()->editMemory(null,"")));space(body,12);searchBar("Search memories or tags",()->refresh());List<JSONObject> list=Store.list(data,"memories");list.sort((a,b)->{int p=Boolean.compare(b.optBoolean("pinned"),a.optBoolean("pinned"));return p==0?Long.compare(b.optLong("updated"),a.optLong("updated")):p;});list.removeIf(m->!contains(m,"title","note","tags"));batch(list,0,true);if(list.isEmpty())empty(query.isEmpty()?"No memories yet":"No matches",query.isEmpty()?"Pin a memory to keep it on Today.":"Try another word or tag.",null);}
    void memoryCard(JSONObject m){LinearLayout c=card(body);line(c,(m.optBoolean("pinned")?"◆  ":"")+m.optString("title"),m.optString("note"));if(!m.optString("tags").isEmpty()){space(c,6);add(c,text(m.optString("tags"),12,ACC,true));}String pic=m.optString("photo");if(!pic.isEmpty()){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setBackground(bg(RAISED,10));iv.setClipToOutline(true);c.addView(iv,new LinearLayout.LayoutParams(-1,dp(130)));thumbnail(iv,pic);}space(c,9);actionRow(c,m.optBoolean("pinned")?"Unpin":"Pin",()->{Store.put(m,"pinned",!m.optBoolean("pinned"));save("memories",m);},"Edit",()->editMemory(m,""));c.setOnClickListener(v->editMemory(m,""));}
    void fixes(){intro("Fixes","Again");add(body,button("+ Record a fix",true,()->editFix(null)));space(body,12);searchBar("Search issue, symptom or solution",()->refresh());List<JSONObject> list=Store.list(data,"fixes");list.sort((a,b)->Long.compare(b.optLong("updated"),a.optLong("updated")));list.removeIf(f->!contains(f,"title","symptoms","steps","tags"));batch(list,0,false);if(list.isEmpty())empty(query.isEmpty()?"No solutions yet":"No matches",query.isEmpty()?"Record the steps that worked.":"Try another word or tag.",null);}
    void fixCard(JSONObject f){LinearLayout c=card(body);line(c,f.optString("title"),f.optString("symptoms"));space(c,8);add(c,text("SOLUTION",11,ACC,true));space(c,3);add(c,text(f.optString("steps"),14,INK,false));if(!f.optString("tags").isEmpty())add(c,text(f.optString("tags"),12,ACC,false));space(c,8);add(c,text("Worked "+f.optInt("works")+" time(s)",12,MUTED,true));space(c,8);actionRow(c,"✓ Worked again",()->{Store.put(f,"works",f.optInt("works")+1);Store.put(f,"updated",System.currentTimeMillis());save("fixes",f);toast("Successful fix recorded");},"Edit",()->editFix(f));}
    void systemPage(String action){
        try{
            Intent i=new Intent(action);
            i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
            i.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,RuleJob.CHANNEL);
            if(action.equals("android.settings.REQUEST_SCHEDULE_EXACT_ALARM"))i.setData(Uri.parse("package:"+getPackageName()));
            startActivity(i);
        }catch(Exception e){toast("Open Android Settings > Apps > Nexo");}
    }
    void enableAlerts(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED
            &&!RuleJob.health(this).getBoolean("asked",false)){
            RuleJob.health(this).edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},21);
        }else systemPage(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
    }
    void setWatch(int m){
        if(m!=WatchPolicy.OFF&&!RuleJob.allowed(this)){
            toast("Allow notifications first, then choose a mode.");enableAlerts();return;
        }
        RuleJob.health(this).edit().putInt("monitorMode",m).apply();
        RuleJob.evaluate(this);refresh();
        
    }
    void monitorPanel(){
        int m=Watcher.mode(this),bits=Watcher.mask(data);
        LinearLayout card=card(body);
        line(card,"Background checks","Plans and opted-in one-time alerts use separate alarms.");
        space(card,14);
        LinearLayout options=row();
        String[] titles={"Off","Saver","Live"};
        for(int i=0;i<3;i++){
            int choice=i;TextView option=button(titles[i],m==i,()->setWatch(choice));
            option.setSelected(m==i);option.setContentDescription(titles[i]+(m==i?", selected":""));
            weight(options,option);if(i<2)options.addView(new View(this),new LinearLayout.LayoutParams(dp(6),1));
        }
        add(card,options);space(card,12);
        String status=m==0?"Manual checks":m==1?"Battery saver":bits==0?"Live · idle":Watcher.listening==bits?"Live · listening":"Live · waiting";
        String detail=m==0?"Checks only while using Nexo.":m==1?"Checks conditions periodically. Short connections may be missed.":"Listens only for the device conditions your active rules use.";
        if(m==2&&bits==0)detail="No active device conditions. Timed rules use alarms.";
        if(m==2&&bits!=0&&Watcher.listening!=bits)detail="Look for the Nexo monitoring notification. If missing, check notification access, then tap Live to retry.";
        TextView modeLabel=text(status,15,ACC,true), description=text(detail,14,MUTED,false);
        add(card,modeLabel);space(card,4);add(card,description);
        if(m==2&&bits!=0&&Watcher.listening!=bits)modeLabel.postDelayed(()->{
            if(modeLabel.isAttachedToWindow()&&Watcher.listening==bits&&Watcher.mode(this)==2){
                modeLabel.setText("Live · listening");
                description.setText("Turn off from the monitoring notification.");
            }
        },1200);
        
        if(m==2&&(bits&1)!=0){
            space(card,10);
            add(card,button("How to test Wi-Fi",false,()->new SecureBuilder().setTitle("Test a reconnect").setMessage("Use an enabled Wi-Fi rule with a current time window. Leave Nexo with Home. Turn Wi-Fi off for five seconds, then reconnect. Check the notification shade with your phone unlocked. A rule that already matches waits for a new connection.").setPositiveButton("Got it",null).show()));
        }
    }
    void deliveryPanel(){
        boolean ready=RuleJob.allowed(this),exact=Wake.exact(this);
        NotificationChannel channel=RuleJob.channel(this);
        LinearLayout c=card(body);
        LinearLayout top=row();weight(top,text("Notifications",18,INK,true));
        top.addView(text(ready?"Enabled":"Blocked",13,ready?ACC:AMBER,true));add(c,top);space(c,8);
        boolean muted=channel!=null&&(channel.getImportance()<NotificationManager.IMPORTANCE_DEFAULT||channel.getSound()==null);
        String info=!ready?"Allow notifications for Nexo and its reminder category.":muted?"The reminder category may be silent. Check its sound settings.":"Reminder text stays inside Nexo. Check the notification shade while unlocked.";
        add(c,text(info,14,MUTED,false));space(c,10);
        if(!ready)add(c,button("Enable notifications",true,this::enableAlerts));
        else actionRow(c,"Test now",()->{toast(RuleJob.post(this,true)?"Test sent to Android":"Could not post test");refresh();},"Test in 1 min",()->{
            try{Wake.arm(this,System.currentTimeMillis()+60000,true);toast(exact?"Test scheduled for one minute from now":"Scheduled. Android may delay the test.");}catch(Exception e){toast("Unable to schedule test");}
        });
        space(c,9);
        add(c,button("Reminder sound & visibility",false,()->systemPage(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)));
        space(c,12);
        add(c,text(exact?"Precise scheduling available":"Approximate scheduling",15,INK,true));
        long at=Wake.next(data,System.currentTimeMillis(),WatchPolicy.background(Watcher.mode(this)));
        if(at!=Long.MAX_VALUE)add(c,text("Next time check · "+shortDate(at),13,MUTED,false));
        if(!exact){space(c,6);add(c,text("Allow Alarms & reminders for more precise time windows and plan alerts.",13,MUTED,false));space(c,8);add(c,button("Alarm access",false,()->systemPage("android.settings.REQUEST_SCHEDULE_EXACT_ALARM")));}
        if(RuleJob.health(this).getBoolean("failed",false))add(c,text("A recent check failed. Retry with Check now.",13,AMBER,false));
        if(Build.VERSION.SDK_INT>=28&&getSystemService(ActivityManager.class).isBackgroundRestricted()){
            space(c,8);add(c,text("Android is restricting background activity for Nexo.",13,AMBER,false));
            add(c,button("App settings",false,()->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())))));
        }
    }
    void rules(){intro("When","Reminders");add(body,button("+ Quick reminder",true,this::quickReminder));space(body,10);if(!RuleJob.allowed(this)){add(body,button("Enable notifications",true,this::enableAlerts));space(body,10);}monitorPanel();LinearLayout status=card(body);int signal=DeviceSignals.sample(this,7|(Watcher.mask(data,false)&8));
      String current=((signal&1)!=0?"Wi-Fi on":"No Wi-Fi")+"  ·  "+((signal&2)!=0?"Plugged in":"Unplugged");
      if(Conditions.level(signal)>=0)current+="  ·  "+Conditions.level(signal)+"%";
      if((signal&8)!=0)current+="  ·  Wired";
      if((signal&16)!=0)current+="  ·  Bluetooth audio";
      line(status,"Device status",current);space(status,9);actionRow(status,"Check now",()->{int n=RuleJob.evaluate(this);refresh();toast(n==0?"No new matches":n+" new reminder(s)");},"+ New rule",()->editRule(null));add(body,button(detailsOpen?"Hide delivery checks":"Delivery checks & test alerts",false,()->{detailsOpen=!detailsOpen;refresh();}));
      if(detailsOpen){space(body,10);diagnostics();}
      section("Your rules","");List<JSONObject> list=Store.list(data,"rules");Calendar clock=Calendar.getInstance();for(JSONObject r:list){if(r.has("onceAt")){onceCard(r);continue;}LinearLayout c=card(body);LinearLayout rr=row();TextView title=text(r.optString("title"),17,INK,true);weight(rr,title);Switch sw=new Switch(this);sw.setChecked(r.optBoolean("enabled",true));sw.setContentDescription("Enable "+r.optString("title"));rr.addView(sw);add(c,rr);sw.setOnCheckedChangeListener((v,on)->{Store.put(r,"enabled",on);Store.put(r,"matched",false);save("rules",r);});space(c,5);String summary=DeviceSignals.summary(r)+DeviceSignals.dayLabel(DeviceSignals.days(r))+" · "+displayClock(r.optInt("from",0))+" – "+displayClock(r.optInt("until",1439));add(c,text(summary,14,MUTED,false));space(c,4);
      add(c,text((r.optBoolean("background",true)?"Follows When mode":"Only while using Nexo")+(r.optInt("cooldown")>0?"  ·  "+r.optInt("cooldown")+" min cooldown":""),13,MUTED,false));space(c,5);add(c,text(!r.optBoolean("enabled",true)?"Paused":DeviceSignals.matches(r,signal,clock.get(Calendar.HOUR_OF_DAY)*60+clock.get(Calendar.MINUTE),clock.get(Calendar.DAY_OF_WEEK))?"Conditions match":"Waiting for conditions",12,ACC,true));if(r.optLong("last")>0)add(c,text("Last triggered "+shortDate(r.optLong("last")),12,MUTED,false));space(c,8);add(c,button("Edit conditions",false,()->editRule(r)));}if(list.isEmpty()&&Store.list(data,"alerts").isEmpty())return;section("Reminder history","Most recent triggers");List<JSONObject>a=Store.list(data,"alerts");Collections.reverse(a);for(JSONObject h:a)if(!h.optBoolean("read"))alertCard(h);
      int finished=0;
      for(JSONObject h:a)if(h.optBoolean("read")&&finished++<10){LinearLayout c=card(body);line(c,h.optString("title"),shortDate(h.optLong("time"))+(h.optBoolean("completed")?" · Done":" · Dismissed"));}
      if(a.size()>0){space(body,6);add(body,button("Clear reminder history",false,()->new SecureBuilder().setTitle("Clear history and cancel all snoozes?").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{Store.update(this,r->Store.put(r,"alerts",new JSONArray()));getSystemService(NotificationManager.class).cancel(5010);RuleJob.evaluate(this);refresh();}).show()));}if(a.isEmpty())empty("No reminders yet","Matching rules will appear here.",null);}
    void plans(){intro("Plans","Ripple");actionRow(body,"+ Add plan",()->editPlan(null),"Import calendar",()->calendarImport());space(body,8);List<Planner.Event> es=events(data);Map<String,Integer> dependents=Planner.countLinks(es);List<String> overlaps=Planner.conflicts(es,Collections.emptyMap());if(!overlaps.isEmpty()){LinearLayout warn=card(body);add(warn,text("Schedule conflicts",15,AMBER,true));add(warn,text(String.join("\n",overlaps),13,INK,false));}List<JSONObject> list=Store.list(data,"plans");list.sort(Comparator.comparingLong(x->x.optLong("start")));String last="";for(JSONObject p:list){String date=date(p.optLong("start"));if(!date.equals(last)){section(date,"");last=date;}LinearLayout c=card(body);line(c,(p.optBoolean("done")?"✓  ":"")+p.optString("title"),time(p.optLong("start"))+" – "+time(p.optLong("start")+p.optInt("duration")*60000L)+" · "+p.optInt("duration")+" min");int lead=p.optInt("lead",-1);if(lead>=0&&!p.optBoolean("done"))add(c,text(lead==0?"Alert at start":"Alert "+lead+" min before",13,ACC,false));JSONObject parent=Store.find(data,"plans",p.optString("parent"));if(parent!=null){space(c,4);add(c,text("↳ After "+parent.optString("title"),13,ACC,true));}int dependent=dependents.getOrDefault(p.optString("id"),0);if(dependent>0)add(c,text(dependent+" linked plan(s)",12,MUTED,false));if(!p.optString("note").isEmpty())add(c,text(p.optString("note"),14,MUTED,false));space(c,11);actionRow(c,p.optBoolean("done")?"Reopen":"Complete",()->{Store.put(p,"done",!p.optBoolean("done"));save("plans",p);},"Edit / Move",()->editPlan(p));}if(list.isEmpty())empty("No plans yet","Link two activities to preview how moving one affects the other.",null);}
    EditText field(String hint,String value,int lines){EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(13),dp(11),dp(13),dp(11));e.setBackground(bg(RAISED,12,LINE));e.setMinLines(lines);e.setSingleLine(lines==1);if(lines>1){e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setGravity(Gravity.TOP|Gravity.START);}privateInput(e);return e;}
    EditText labeled(LinearLayout p,String label,String hint,String value,int lines){add(p,text(label,13,ACC,true));space(p,5);EditText e=field(hint,value,lines);add(p,e);space(p,13);return e;}
    LinearLayout editor(){LinearLayout p=col();privateView(p);p.setPadding(dp(22),dp(12),dp(22),dp(6));return p;}
    AlertDialog dialog(String title,LinearLayout p,String primary, Runnable[] save){ScrollView s=new ScrollView(this);s.setFillViewport(false);s.addView(p);AlertDialog d=new SecureBuilder().setTitle(title).setView(s).setNegativeButton("Cancel",null).setPositiveButton(primary,null).create();d.setOnShowListener(v->{d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{if(save[0]!=null)save[0].run();});d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);});d.show();return d;}
    String val(EditText e){return e.getText().toString().trim();}
    void editMemory(JSONObject old,String shared){
      LinearLayout p=editor();EditText title=labeled(p,"Title","e.g. Apartment Wi-Fi",""+(old==null?"":old.optString("title")),1);EditText note=labeled(p,"What should I remember?","A detail, instructions or a useful discovery",old==null?shared:old.optString("note"),4);EditText tags=labeled(p,"Tags","home, university, shopping",old==null?"":old.optString("tags"),1);
      String[] photo={old==null?"":old.optString("photo")};ImageView preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.CENTER_CROP);preview.setBackground(bg(RAISED,12));preview.setClipToOutline(true);p.addView(preview,new LinearLayout.LayoutParams(-1,dp(120)));setPhotoPreview(preview,photo[0]);space(p,7);
      add(p,button("Add local photo",false,()->{photoTarget=photo;photoPreview=preview;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_LOCAL_ONLY,true);startActivityForResult(i,PHOTO);}));space(p,7);add(p,button("Remove photo",false,()->{photo[0]="";setPhotoPreview(preview,"");}));space(p,7);CheckBox pin=new CheckBox(this);pin.setText("Pin to Today");pin.setChecked(old!=null&&old.optBoolean("pinned"));add(p,pin);
      if(old!=null){space(p,8);add(p,button("Delete memory",false,()->deleteAndCloseLater("memories",old,p)));}Runnable[] sr={null};AlertDialog d=dialog(old==null?"New memory":"Edit memory",p,"Save",sr);sr[0]=()->{if(val(title).isEmpty()){title.setError("Add a title");return;}JSONObject m=base(old,"memories");Store.put(m,"title",val(title));Store.put(m,"note",val(note));Store.put(m,"tags",val(tags));Store.put(m,"photo",photo[0]);Store.put(m,"pinned",pin.isChecked());Store.put(m,"updated",System.currentTimeMillis());save("memories",m);d.dismiss();switchTab("Recall");};if(old!=null)registerEditor(p,d);
    }
    final Map<View,AlertDialog> editors=new WeakHashMap<>();
    void registerEditor(View v,AlertDialog d){editors.put(v,d);d.setOnDismissListener(x->editors.remove(v));}
    void deleteAndCloseLater(String key,JSONObject old,View p){AlertDialog d=editors.get(p);if(d!=null)d.dismiss();delete(key,old);}
    void setPhotoPreview(ImageView preview,String encoded){if(encoded.isEmpty()){preview.setVisibility(View.GONE);return;}try{byte[] b=android.util.Base64.decode(encoded,0);preview.setImageBitmap(BitmapFactory.decodeByteArray(b,0,b.length));preview.setVisibility(View.VISIBLE);}catch(Exception e){preview.setVisibility(View.GONE);}}
    void editFix(JSONObject old){LinearLayout p=editor();EditText title=labeled(p,"Problem","e.g. Printer won't connect",old==null?"":old.optString("title"),1);EditText symptoms=labeled(p,"Symptoms / error","What happened?",old==null?"":old.optString("symptoms"),3);EditText steps=labeled(p,"What actually worked","Record step-by-step instructions",old==null?"":old.optString("steps"),5);EditText tags=labeled(p,"Tags","printer, campus, home",old==null?"":old.optString("tags"),1);if(old!=null){space(p,8);add(p,button("Delete fix",false,()->deleteAndCloseLater("fixes",old,p)));}Runnable[] sr={null};AlertDialog d=dialog(old==null?"New proven fix":"Edit fix",p,"Save",sr);sr[0]=()->{if(val(title).isEmpty()){title.setError("Name the issue");return;}if(val(steps).isEmpty()){steps.setError("Record the solution");return;}JSONObject f=base(old,"fixes");Store.put(f,"title",val(title));Store.put(f,"symptoms",val(symptoms));Store.put(f,"steps",val(steps));Store.put(f,"tags",val(tags));Store.put(f,"works",old==null?1:old.optInt("works"));Store.put(f,"updated",System.currentTimeMillis());save("fixes",f);d.dismiss();switchTab("Again");};if(old!=null)registerEditor(p,d);}
    CheckBox check(LinearLayout p,String label,boolean checked){CheckBox c=new CheckBox(this);c.setText(label);c.setTextColor(INK);c.setChecked(checked);add(p,c);return c;}
    void timePick(int[] t,int index,TextView label,String prefix){int m=t[index];new SecureTimePicker((view,h,mi)->{t[index]=h*60+mi;label.setText(prefix+displayClock(t[index]));},m/60,m%60,false).show();}
    Spinner condition(LinearLayout p,String label,int value,String... choices){
        add(p,text(label,13,MUTED,true));Spinner select=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        select.setAdapter(adapter);select.setSelection(value>=0&&value<choices.length?value:0);
        select.setContentDescription(label);select.setMinimumHeight(dp(48));add(p,select);space(p,4);return select;
    }
    void editRule(JSONObject old){editRule(old,false);}
    void editRule(JSONObject old,boolean draft){LinearLayout p=editor();EditText title=labeled(p,"Remind me to…","e.g. Download lectures",old==null?"":old.optString("title"),1);Spinner combination=condition(p,"Device conditions",old!=null&&old.optBoolean("any")?1:0,"Match all selected","Match any selected");space(p,7);
      Spinner wifi=condition(p,"Wi-Fi",old==null?0:DeviceSignals.wifi(old),"Any","Connected","Disconnected");
      Spinner power=condition(p,"Power",old==null?0:DeviceSignals.power(old),"Any","Plugged in","Unplugged");
      Spinner battery=condition(p,"Battery",old==null?0:old.optInt("batteryMode"),"Any","At or below","At or above");
      LinearLayout thresholdGroup=col();add(p,thresholdGroup);
      EditText percent=labeled(thresholdGroup,"Battery percentage","0 to 100",String.valueOf(old==null?20:old.optInt("threshold",20)),1);
      percent.setInputType(InputType.TYPE_CLASS_NUMBER);
      thresholdGroup.setVisibility(battery.getSelectedItemPosition()==0?View.GONE:View.VISIBLE);
      battery.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
        public void onItemSelected(AdapterView<?> parent,View v,int index,long id){thresholdGroup.setVisibility(index==0?View.GONE:View.VISIBLE);}
        public void onNothingSelected(AdapterView<?> parent){}
      });
      Spinner audio=condition(p,"Audio output",old==null?0:old.optInt("audioMode"),"Any","Wired or USB headset","Bluetooth audio","Wired or Bluetooth audio","No wired or Bluetooth audio");
      add(p,text("Matching conditions can trigger immediately when saved. Audio checks use output type only.",13,MUTED,false));space(p,6);
      int[] days={old==null?127:DeviceSignals.days(old)};
      TextView choose=button(DeviceSignals.dayLabel(days[0]),false,()->{});
      choose.setOnClickListener(v->{
          boolean[] selected=new boolean[7];
          for(int i=0;i<7;i++)selected[i]=(days[0]&(1<<i))!=0;
          new SecureBuilder().setTitle("Start days").setMultiChoiceItems(new String[]{"Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"},selected,(dlg,i,on)->selected[i]=on)
            .setNegativeButton("Cancel",null).setPositiveButton("Apply",(dlg,w)->{
                int mask=0;for(int i=0;i<7;i++)if(selected[i])mask|=1<<i;
                if(mask==0){toast("Choose at least one day. Previous days kept.");return;}
                days[0]=mask;choose.setText(DeviceSignals.dayLabel(mask));choose.setContentDescription(choose.getText());
            }).show();
      });
      add(p,text("Start days and time always apply",13,MUTED,false));add(p,choose);
      CheckBox daily=check(p,"Re-arm when a new day begins",old==null||old.optBoolean("daily"));
      CheckBox background=check(p,"Allow background checks in Saver or Live",old==null||old.optBoolean("background",true));
      space(p,10);add(p,text("Minimum time between alerts",13,ACC,true));
      int[] delays={0,5,15,30,60,120,240};
      Spinner cooldown=new Spinner(this);ArrayAdapter<String> choices=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"Every new match","5 minutes","15 minutes","30 minutes","1 hour","2 hours","4 hours"});
      choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);cooldown.setAdapter(choices);
      for(int k=0;k<delays.length;k++)if(delays[k]==(old==null?0:old.optInt("cooldown")))cooldown.setSelection(k);
      add(p,cooldown);space(p,8);add(p,text("Matches during cooldown are skipped. Snoozes use their own timer.",13,MUTED,false));space(p,7);int[] t={old==null?0:old.optInt("from"),old==null?1439:old.optInt("until")};TextView start=button("From: "+displayClock(t[0]),false,()->{});start.setOnClickListener(v->timePick(t,0,start,"From: "));add(p,start);space(p,7);TextView end=button("Until: "+displayClock(t[1]),false,()->{});end.setOnClickListener(v->timePick(t,1,end,"Until: "));add(p,end);space(p,10);add(p,text("Triggers once when conditions become true; daily re-arm also allows the first match on each new day. Checks are approximate, not exact. Overnight ranges are supported.",13,MUTED,false));if(Watcher.mode(this)==0){space(p,8);add(p,text("Background checks are off. Choose Live in When for connection alerts while away.",13,AMBER,false));}if(old!=null&&!draft){space(p,8);add(p,button("Delete rule",false,()->deleteAndCloseLater("rules",old,p)));}Runnable[] sr={null};AlertDialog d=dialog(draft?"Review recurring reminder":old==null?"New conditional reminder":"Edit rule",p,"Save rule",sr);sr[0]=()->{if(val(title).isEmpty()){title.setError("Enter a reminder");return;}int limit=20;
      if(battery.getSelectedItemPosition()!=0)try{limit=Integer.parseInt(val(percent));if(limit<0||limit>100)throw new NumberFormatException();}catch(NumberFormatException ex){percent.setError("Enter 0 to 100");percent.requestFocus();return;}
      JSONObject r=base(old,"rules");Store.put(r,"title",val(title));
      Store.put(r,"wifiMode",wifi.getSelectedItemPosition());Store.put(r,"powerMode",power.getSelectedItemPosition());
      Store.put(r,"wifi",wifi.getSelectedItemPosition()==1);Store.put(r,"charging",power.getSelectedItemPosition()==1);
      Store.put(r,"batteryMode",battery.getSelectedItemPosition());Store.put(r,"threshold",limit);Store.put(r,"audioMode",audio.getSelectedItemPosition());
      Store.put(r,"weekdays",days[0]==62);Store.put(r,"days",days[0]);Store.put(r,"any",combination.getSelectedItemPosition()==1);Store.put(r,"daily",daily.isChecked());Store.put(r,"background",background.isChecked());Store.put(r,"cooldown",delays[cooldown.getSelectedItemPosition()]);Store.put(r,"from",t[0]);Store.put(r,"until",t[1]);Store.put(r,"enabled",old==null||old.optBoolean("enabled",true));Store.put(r,"matched",false);save("rules",r);d.dismiss();switchTab("When");if(Watcher.mode(this)==0)toast("For reminders while away, choose Saver or Live.");RuleJob.schedule(this);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},21);}else{RuleJob.evaluate(this);refresh();}};if(old!=null)registerEditor(p,d);}
    @Override public void onRequestPermissionsResult(int req,String[] perms,int[] grants){super.onRequestPermissionsResult(req,perms,grants);if(req==22){if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)whenOpen(this::calendarImport);else toast("Calendar permission not granted");}if(req==21){RuleJob.health(this).edit().putBoolean("asked",true).apply();RuleJob.evaluate(this);refresh();if(grants.length==0||grants[0]!=PackageManager.PERMISSION_GRANTED)toast("Reminders still appear in Nexo's history");}}
    void editPlan(JSONObject old){
      LinearLayout p=editor();EditText title=labeled(p,"Activity","e.g. Pick up groceries",old==null?"":old.optString("title"),1);Calendar cal=Calendar.getInstance();if(old!=null)cal.setTimeInMillis(old.optLong("start"));else{cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);cal.add(Calendar.MINUTE,15-cal.get(Calendar.MINUTE)%15);}TextView day=button("Date: "+date(cal.getTimeInMillis()),false,()->{});day.setOnClickListener(v->new SecureDatePicker((a,y,m,d)->{cal.set(y,m,d);day.setText("Date: "+date(cal.getTimeInMillis()));},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show());add(p,day);space(p,8);TextView time=button("Start: "+time(cal.getTimeInMillis()),false,()->{});time.setOnClickListener(v->new SecureTimePicker((a,h,m)->{cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,m);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);time.setText("Start: "+time(cal.getTimeInMillis()));},cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),false).show());add(p,time);space(p,12);EditText duration=labeled(p,"Duration in minutes","30",old==null?"30":String.valueOf(old.optInt("duration",30)),1);duration.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);EditText note=labeled(p,"Notes (optional)","What to bring or prepare",old==null?"":old.optString("note"),3);
      List<String> names=new ArrayList<>(),ids=new ArrayList<>();names.add("No dependency");ids.add("");List<Planner.Event> es=events(Store.read(this));int selected=0;for(Planner.Event e:es){if(old!=null&&Planner.dependsOn(es,e.id,old.optString("id")))continue;names.add(e.title+" · "+shortDate(e.start));ids.add(e.id);if(old!=null&&old.optString("parent").equals(e.id))selected=ids.size()-1;}
      int[] minutes={-1,0,5,10,15,30,60};
      Spinner reminder=new Spinner(this);ArrayAdapter<String> alarms=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"Off","At start","5 minutes before","10 minutes before","15 minutes before","30 minutes before","1 hour before"});
      alarms.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);reminder.setAdapter(alarms);
      int value=old==null?0:old.optInt("lead",-1);
      for(int j=0;j<minutes.length;j++)if(minutes[j]==value)reminder.setSelection(j);
      add(p,text("Plan reminder",13,ACC,true));add(p,reminder);space(p,12);
      add(p,text("Linked activity",13,ACC,true));
      Spinner spin=new Spinner(this);ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spin.setAdapter(ad);spin.setSelection(selected);add(p,spin);space(p,8);add(p,text("Moving a plan can move its dependent activities by the same amount. Nexo previews the impact before applying it.",13,MUTED,false));if(old!=null){space(p,7);add(p,button("Delete plan",false,()->deleteAndCloseLater("plans",old,p)));}
      Runnable[] sr={null};AlertDialog d=dialog(old==null?"New plan":"Edit or move plan",p,"Review",sr);if(old!=null)registerEditor(p,d);sr[0]=()->{if(val(title).isEmpty()){title.setError("Enter an activity");return;}int dur;try{dur=Integer.parseInt(val(duration));if(dur<1||dur>1440)throw new Exception();}catch(Exception ex){duration.setError("Enter 1–1440 minutes");return;}JSONObject record=Store.obj("id",old==null?Store.id():old.optString("id"),"created",old==null?System.currentTimeMillis():old.optLong("created"),"title",val(title),"start",cal.getTimeInMillis(),"duration",dur,"note",val(note),"parent",ids.get(spin.getSelectedItemPosition()),"done",old!=null&&old.optBoolean("done"),"calendarKey",old==null?"":old.optString("calendarKey"));
        Store.put(record,"lead",minutes[reminder.getSelectedItemPosition()]);
        if(old!=null)Store.put(record,"sentAt",old.optLong("sentAt"));
        reviewPlan(d,old,record);
      };
    }
    void reviewPlan(AlertDialog editor,JSONObject old,JSONObject record){
      JSONObject current=Store.read(this);List<Planner.Event> es=events(current);Map<String,Long> shifted=new LinkedHashMap<>();if(old!=null&&record.optLong("start")!=old.optLong("start"))shifted.putAll(Planner.shift(es,record.optString("id"),record.optLong("start")));shifted.put(record.optString("id"),record.optLong("start"));es.removeIf(e->e.id.equals(record.optString("id")));es.add(new Planner.Event(record.optString("id"),record.optString("title"),record.optString("parent"),record.optLong("start"),record.optInt("duration"),record.optBoolean("done")));
      StringBuilder msg=new StringBuilder(record.optString("title")+"\n"+shortDate(record.optLong("start"))+" · "+record.optInt("duration")+" min\n");for(Planner.Event e:es)if(!e.id.equals(record.optString("id"))&&shifted.containsKey(e.id))msg.append("\n↳ ").append(e.title).append("\n").append(shortDate(e.start)).append(" → ").append(shortDate(shifted.get(e.id))).append("\n");List<String> conflicts=Planner.conflicts(es,shifted);if(!conflicts.isEmpty())msg.append("\nPotential conflicts:\n• ").append(String.join("\n• ",conflicts));else msg.append("\nNo conflicts detected in saved plans.");
      new SecureBuilder().setTitle(shifted.size()>1?"Ripple preview · "+shifted.size()+" plans":"Review plan").setMessage(msg.toString()).setNegativeButton("Go back",null).setPositiveButton(conflicts.isEmpty()?"Apply":"Apply anyway",(dlg,w)->{Store.update(this,r->{Store.upsert(r,"plans",record);for(Map.Entry<String,Long> e:shifted.entrySet()){JSONObject x=Store.find(r,"plans",e.getKey());if(x!=null)Store.put(x,"start",e.getValue());}});editor.dismiss();RuleJob.evaluate(this);switchTab("Ripple");toast("Plan saved");if(record.optInt("lead",-1)>=0&&!RuleJob.allowed(this))enableAlerts();}).show();
    }

    boolean contextMatch(String a,String b){
      Set<String> tokens=new HashSet<>(Arrays.asList(a.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));
      Set<String> ignore=new HashSet<>(Arrays.asList("with","from","this","that","then","your","have","need","plan","work","today","tomorrow","about","after","before","take","make","will","some","into"));
      for(String word:b.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))if(word.length()>=4&&!ignore.contains(word)&&tokens.contains(word))return true;return false;
    }
    void calendarImport(){
      if(checkSelfPermission(Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},22);return;}
      long now=System.currentTimeMillis(),end=now+7*86400000L;
      Uri.Builder uri=CalendarContract.Instances.CONTENT_URI.buildUpon();ContentUris.appendId(uri,now);ContentUris.appendId(uri,end);
      List<JSONObject> items=new ArrayList<>();List<String> labels=new ArrayList<>();Set<String> existing=new HashSet<>();for(JSONObject x:Store.list(Store.read(this),"plans"))existing.add(x.optString("calendarKey"));
      try(Cursor cur=getContentResolver().query(uri.build(),new String[]{"event_id","title","begin","end","allDay","description"},null,null,"begin ASC")){
        if(cur!=null)while(cur.moveToNext()&&items.size()<100){long start=cur.getLong(2),finish=cur.getLong(3);if(cur.getInt(4)!=0||finish<=start||finish<=now)continue;String key=cur.getLong(0)+":"+start;if(existing.contains(key))continue;String title=cur.getString(1);if(title==null||title.trim().isEmpty())title="Calendar event";int duration=(int)Math.min(1440,Math.max(1,(finish-start)/60000));String desc=cur.getString(5);items.add(Store.obj("id",Store.id(),"title",title,"start",start,"duration",duration,"parent","","done",false,"note",desc==null?"":desc,"created",now,"calendarKey",key));labels.add(title+" — "+shortDate(start));existing.add(key);}
      }catch(Exception e){toast("Unable to read device calendars");return;}
      if(items.isEmpty()){toast("No new timed events in the next 7 days");return;}
      boolean[] selected=new boolean[items.size()];
      new SecureBuilder().setTitle("Import upcoming calendar events").setMultiChoiceItems(labels.toArray(new String[0]),selected,(d,i,on)->selected[i]=on).setNegativeButton("Cancel",null).setPositiveButton("Import selected",(d,w)->{int n=0;for(boolean v:selected)if(v)n++;if(n==0){toast("No events selected");return;}Store.update(this,r->{for(int i=0;i<items.size();i++)if(selected[i])Store.upsert(r,"plans",items.get(i));});switchTab("Ripple");toast(n+" event(s) imported as local copies");}).show();
    }
    void settings(){
      String[] opts={"Privacy center","Export encrypted backup","Import encrypted backup","Notification settings","Delete all local data","Appearance  ·  "+(oled?"OLED black":"Paper white"),"Motion test  ·  10 seconds","Motion & touch","Storage & battery"};
      new SecureBuilder().setTitle("Nexo · Settings").setItems(opts,(d,w)->{
        if(w==0)privacyCenter();
        if(w==1){new SecureBuilder().setTitle("Export a protected backup").setMessage("Your backup will be password-encrypted before it leaves the app. Choose an on-device folder. Nexo requests local-only storage, but your file provider controls the destination. Keep the password safe; there is no recovery.").setNegativeButton("Cancel",null).setPositiveButton("Choose file",(a,b)->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/octet-stream");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_LOCAL_ONLY,true);i.putExtra(Intent.EXTRA_TITLE,"Nexo-backup.nexo");startActivityForResult(i,EXPORT);}).show();}
        if(w==2){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_LOCAL_ONLY,true);startActivityForResult(i,IMPORT);}
        if(w==3){detailsOpen=true;switchTab("When");}
        if(w==4)deleteVault();if(w==5)appearance();if(w==6)motionTest();if(w==7)preferencesMotion();if(w==8)resourcesPanel();
      }).show();
    }
    void privacyCenter(){
      LinearLayout p=editor();
      line(p,"App lock","Android verifies your identity when opening Nexo or returning from the background. Tap the lock icon to lock immediately.");space(p,16);
      line(p,"When monitoring","Off by default. Live uses network, power, battery and audio events as needed. It stores no audio, device names or network names. Background checks read a separate encrypted schedule without titles, photos or notes.");space(p,16);line(p,"On-device encrypted vault","AES-256-GCM encryption with a non-exportable Android Keystore key. Stored in Nexo's private Android sandbox.");space(p,16);
      line(p,"No network access","Nexo has no Internet permission, account, analytics, ads, cloud API, or automatic sync.");space(p,16);
      line(p,"Screen and notification privacy","Protected windows, private generic notifications, and keyboard learning opt-out requests.");space(p,16);
      line(p,"Backups under your control","Automatic backup and device-transfer exclusions. Manual exports are password encrypted. An external file provider may manage the chosen file.");space(p,16);
      line(p,"Limited permissions","Network connection state, optional calendar read access, optional notifications, vibration, optional alarms, foreground monitoring and reboot scheduling. No location, microphone, contacts or broad photo/storage access.");space(p,16);
      line(p,"External input","Photos are selected individually via Android's local-only picker and re-encoded. Calendar entries are optional local copies. Voice dictation and external share capture are disabled in this build.");space(p,16);
      line(p,"Your protection boundary","Android sandboxing and encryption protect against ordinary app access, not a rooted or compromised device, an untrusted keyboard, or someone who knows your device credential. Nexo requires Android authentication when opened and after leaving the app.");
      ScrollView sc=new ScrollView(this);sc.addView(p);
      new SecureBuilder().setTitle("Privacy center · 2.0").setView(sc).setPositiveButton("Close",null).show();
    }
    void deleteVault(){
      new SecureBuilder().setTitle("Permanently delete Nexo data?").setMessage("All memories, fixes, rules, plans and reminder history on this device will be deleted. This cannot be undone. Previously exported backups are not deleted.").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{
        LinearLayout p=editor();EditText confirm=labeled(p,"Type DELETE to confirm","DELETE","",1);
        Runnable[] sr={null};AlertDialog dlg=dialog("Confirm deletion",p,"Delete data",sr);sr[0]=()->{if(!"DELETE".equals(val(confirm))){confirm.setError("Type DELETE");return;}try{RuleJob.health(this).edit().clear().apply();stopService(new Intent(this,Watcher.class));RuleJob.configure(this,false);Store.destroy(this);Wake.arm(this,Long.MAX_VALUE,false);Wake.arm(this,Long.MAX_VALUE,true);getSystemService(NotificationManager.class).cancelAll();dlg.dismiss();switchTab("Today");toast("Local vault deleted");}catch(Exception e){toast("Could not complete deletion");}};
      }).show();
    }
    interface PasswordTask{void run(char[] password);}
    void passwordDialog(boolean creating,PasswordTask task){
      LinearLayout p=editor();EditText pass=labeled(p,"Backup password","", "",1);pass.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);privateInput(pass);
      EditText confirm=creating?labeled(p,"Confirm password","","",1):null;
      if(confirm!=null){confirm.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);privateInput(confirm);}
      add(p,text(creating?"At least 12 characters. There is no password recovery.":"Enter the password used when exporting this backup.",13,MUTED,false));
      Runnable[] sr={null};AlertDialog dlg=dialog(creating?"Encrypt backup":"Unlock backup",p,creating?"Encrypt":"Unlock",sr);
      sr[0]=()->{
        int len=pass.length();if(creating&&len<12){pass.setError("Use at least 12 characters");return;}if(len==0){pass.setError("Enter password");return;}
        char[] secret=new char[len];pass.getText().getChars(0,len,secret,0);
        if(confirm!=null){char[] check=new char[confirm.length()];confirm.getText().getChars(0,check.length,check,0);boolean same=Arrays.equals(secret,check);Arrays.fill(check,'\0');if(!same){Arrays.fill(secret,'\0');confirm.setError("Passwords do not match");return;}}
        pass.getText().clear();if(confirm!=null)confirm.getText().clear();dlg.dismiss();task.run(secret);
      };
    }
    void encryptedExport(Uri uri,char[] password){
      toast("Encrypting backup…");
      new Thread(()->{
        byte[] raw=null,blob=null;
        try{raw=Store.read(this).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);if(raw.length>29*1024*1024)throw new IOException("Backup too large");blob=VaultCrypto.encryptBackup(raw,password);try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException();out.write(blob);}runOnUiThread(()->toast("Encrypted backup exported"));}
        catch(Exception e){runOnUiThread(()->toast("Could not export encrypted backup"));}
        finally{Arrays.fill(password,'\0');if(raw!=null)Arrays.fill(raw,(byte)0);if(blob!=null)Arrays.fill(blob,(byte)0);}
      },"nexo-backup-export").start();
    }
    void whenOpen(Runnable action){if(isDestroyed()||isFinishing())return;if(locked)afterUnlock=action;else action.run();}
    void encryptedImport(Uri uri,char[] password){
      toast("Unlocking backup…");
      new Thread(()->{
        byte[] blob=null,raw=null;
        try{blob=readBytes(getContentResolver().openInputStream(uri),30*1024*1024);raw=VaultCrypto.decryptBackup(blob,password);JSONObject imported=Store.validate(new String(raw,java.nio.charset.StandardCharsets.UTF_8));
          runOnUiThread(()->whenOpen(()->new SecureBuilder().setTitle("Replace local Nexo data?").setMessage("The authenticated backup will replace your current memories, fixes, rules, plans and reminder history. This cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Replace",(d,w)->{try{Store.write(this,imported);getSystemService(NotificationManager.class).cancelAll();RuleJob.evaluate(this);switchTab("Today");toast("Encrypted backup imported");}catch(Exception e){toast("Could not replace the vault");}}).show()));}
        catch(Exception e){runOnUiThread(()->toast("Cannot unlock backup. Check password and file."));}
        finally{Arrays.fill(password,'\0');if(blob!=null)Arrays.fill(blob,(byte)0);if(raw!=null)Arrays.fill(raw,(byte)0);}
      },"nexo-backup-import").start();
    }
    byte[] readBytes(InputStream in,int limit)throws Exception{try(InputStream stream=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=stream.read(b))!=-1){if(out.size()+n>limit)throw new IOException("File too large");out.write(b,0,n);}return out.toByteArray();}}
    @Override protected void onActivityResult(int request,int result,Intent i){super.onActivityResult(request,result,i);
      if(request==AUTH){boolean pending=authenticating;authenticating=false;if(pending&&result==RESULT_OK)unlock();return;}
      if(locked){afterUnlock=()->handlePicker(request,result,i);return;}handlePicker(request,result,i);}
    void handlePicker(int request,int result,Intent i){if(result!=RESULT_OK||i==null)return;try{
      if(request==PHOTO&&photoTarget!=null&&i.getData()!=null){Uri u=i.getData();BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;try(InputStream s=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(s,null,opt);}int sample=1;while(Math.max(opt.outWidth,opt.outHeight)/sample>1400)sample*=2;opt.inJustDecodeBounds=false;opt.inSampleSize=sample;Bitmap bmp;try(InputStream s=getContentResolver().openInputStream(u)){bmp=BitmapFactory.decodeStream(s,null,opt);}if(bmp==null)throw new IOException("Cannot open image");int max=Math.max(bmp.getWidth(),bmp.getHeight());if(max>700)bmp=Bitmap.createScaledBitmap(bmp,Math.max(1,bmp.getWidth()*700/max),Math.max(1,bmp.getHeight()*700/max),true);ByteArrayOutputStream out=new ByteArrayOutputStream();bmp.compress(Bitmap.CompressFormat.JPEG,82,out);photoTarget[0]=android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);setPhotoPreview(photoPreview,photoTarget[0]);photoTarget=null;photoPreview=null;}
      if(request==EXPORT&&i.getData()!=null){Uri u=i.getData();passwordDialog(true,password->encryptedExport(u,password));}
      if(request==IMPORT&&i.getData()!=null){Uri u=i.getData();passwordDialog(false,password->encryptedImport(u,password));}
    }catch(Exception e){toast("Unable to complete this action");}}
}
