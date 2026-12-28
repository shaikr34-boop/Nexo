package com.nexo.life;
import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.*;
import org.json.*;
import java.util.*;

public class RuleJob extends JobService {
    static volatile long lastSignal,lastScheduled;
    static final String CHANNEL="nexo_conditions";
    static void schedule(Context c){if(!WatchPolicy.background(Watcher.mode(c)))configure(c,false);}
    static void configure(Context c,boolean enabled){JobScheduler j=c.getSystemService(JobScheduler.class);if(!enabled){if(j.getPendingJob(101)!=null)j.cancel(101);return;}if(j.getPendingJob(101)==null)j.schedule(new JobInfo.Builder(101,new ComponentName(c,RuleJob.class)).setPeriodic(15*60*1000L).setPersisted(true).build());}
    static boolean wifi(Context c){ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);for(Network n:cm.getAllNetworks()){
        NetworkCapabilities cap=cm.getNetworkCapabilities(n);
        if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))return true;
    }return false;}
    static boolean charging(Context c){Intent b=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));return b!=null&&b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;}
    static NotificationChannel channel(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=m.getNotificationChannel(CHANNEL);
        if(ch==null){
            ch=new NotificationChannel(CHANNEL,"Nexo reminders",NotificationManager.IMPORTANCE_HIGH);
            ch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            ch.enableVibration(true);
            m.createNotificationChannel(ch);
            ch=m.getNotificationChannel(CHANNEL);
        }
        return ch;
    }
    static boolean allowed(Context c){
        NotificationChannel ch=channel(c);
        return (Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
            &&c.getSystemService(NotificationManager.class).areNotificationsEnabled()&&ch!=null&&ch.getImportance()>0;
    }
    static SharedPreferences health(Context c){return c.getSharedPreferences("delivery",0);}
    static void error(Context c){health(c).edit().putBoolean("failed",true).apply();}
    static PendingIntent action(Context c,String name,int id){
        Intent i=new Intent(c,MainActivity.class).setAction("com.nexo.life."+name)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static boolean post(Context c,boolean test){
        try{
            if(!allowed(c)){health(c).edit().putString("postState","Blocked by notification settings").apply();return false;}
            Intent i=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder builder=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.notify_mark)
                .setContentTitle(test?"Nexo test":"Nexo reminder")
                .setContentText(test?"This is a test notification.":"Unlock Nexo to view your reminders.")
                .setCategory(Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_SECRET)
                .setLocalOnly(true).setContentIntent(pi).setAutoCancel(true).setShowWhen(true);
            if(!test){
                builder.addAction(new Notification.Action.Builder(R.drawable.notify_mark,"Snooze",action(c,"SNOOZE",5101)).build());
                builder.addAction(new Notification.Action.Builder(R.drawable.notify_mark,"Done",action(c,"DONE",5102)).build());
            }
            Notification n=builder.build();
            c.getSystemService(NotificationManager.class).notify(test?5011:5010,n);
            health(c).edit().putBoolean("failed",false).putString("postState",test?"Test accepted by Android":"Reminder accepted by Android").apply();
            return true;
        }catch(RuntimeException e){health(c).edit().putString("postState","Android rejected the notification").apply();error(c);return false;}
    }
    static void alert(JSONObject root,JSONObject item,String kind,long now){
        Store.arr(root,"alerts").put(Store.obj("id",Store.id(),"time",now,kind,item.optString("id"),"read",false,"posted",false));
    }
    static int evaluate(Context c){return runChecks(c,false,-1);}
    static int background(Context c,int state){return runChecks(c,true,state);}
    static int runChecks(Context c,boolean background,int state){
      synchronized(Store.class){
        int mode=Watcher.mode(c);
        boolean checkRules=!background||WatchPolicy.background(mode);
        JSONObject root=Schedule.background(c);
        if(root==null){
            if(background)return 0;
            Store.read(c);root=Schedule.background(c);
            if(root==null)return 0;
        }
        int mask=checkRules?Watcher.mask(root,background):0;
        int snapshot=state>=0?state:DeviceSignals.sample(c,mask);
        Calendar clock=Calendar.getInstance();long now=clock.getTimeInMillis();
        int minute=clock.get(Calendar.HOUR_OF_DAY)*60+clock.get(Calendar.MINUTE),day=clock.get(Calendar.DAY_OF_WEEK);
        String today=clock.get(Calendar.YEAR)+"-"+clock.get(Calendar.DAY_OF_YEAR);
        boolean changed=false;int count=0;
        Set<String> waitingRules=new HashSet<>();
        Set<String> restricted=new HashSet<>();
        for(JSONObject a:Store.list(root,"alerts"))if(a.has("rule")&&a.optLong("snooze")>0&&!a.optBoolean("read"))waitingRules.add(a.optString("rule"));
        for(JSONObject r:Store.list(root,"rules")){
            if(r.has("onceAt")){
                boolean allow=r.optBoolean("background",false);
                if(Once.due(r.optLong("onceAt"),r.optLong("last"),r.optBoolean("enabled",true),background,allow,now)){
                    alert(root,r,"rule",now);
                    if(allow){
                        JSONArray alerts=Store.arr(root,"alerts");
                        Store.put(alerts.optJSONObject(alerts.length()-1),"timer",true);
                    }
                    Store.put(r,"last",now);changed=true;count++;
                }
                if(!allow)restricted.add(r.optString("id"));
                continue;
            }
            if(!r.optBoolean("background",true))restricted.add(r.optString("id"));
            if(!AlertPolicy.eligible(background,checkRules,r.optBoolean("background",true)))continue;
            boolean match=DeviceSignals.matches(r,snapshot,minute,day);
            boolean waiting=waitingRules.contains(r.optString("id"));
            if(!waiting&&!AlertPolicy.cooldown(r.optLong("last"),r.optInt("cooldown"),now)&&RuleLogic.shouldFire(match,r.optBoolean("matched"),r.optBoolean("daily"),today,r.optString("lastDay"))){
                alert(root,r,"rule",now);count++;changed=true;
                Store.put(r,"last",now);Store.put(r,"lastDay",today);
            }
            if(match!=r.optBoolean("matched")){Store.put(r,"matched",match);changed=true;}
        }
        for(JSONObject p:Store.list(root,"plans")){
            long start=p.optLong("start");int lead=p.optInt("lead",-1);
            if(Timing.planDue(now,start,lead,p.optLong("sentAt"),p.optBoolean("done"))){
                alert(root,p,"plan",now);count++;changed=true;Store.put(p,"sentAt",Timing.due(start,lead));
            }
        }
        for(JSONObject a:Store.list(root,"alerts")){
            if(AlertPolicy.due(a.optBoolean("read"),a.optLong("snooze"),now)){
                Store.put(a,"snooze",0L);Store.put(a,"time",now);Store.put(a,"timer",true);
                Store.put(a,"posted",false);changed=true;count++;
            }
        }
        JSONArray history=Store.arr(root,"alerts");while(history.length()>100){
            int index=0;while(index<history.length()&&history.optJSONObject(index).optLong("snooze")>now)index++;
            if(index==history.length())break;
            history.remove(index);changed=true;
        }
        if(changed)Schedule.save(c,root);
        List<JSONObject> queue=new ArrayList<>();
        for(JSONObject a:Store.list(root,"alerts")){
            boolean permitted=!a.has("rule")||a.optBoolean("timer")||AlertPolicy.eligible(background,checkRules,!restricted.contains(a.optString("rule")));
            if(permitted&&a.optLong("snooze")==0&&Timing.pending(a.optBoolean("read"),a.optBoolean("posted",true),now-a.optLong("time")))queue.add(a);
        }
        if(!queue.isEmpty()&&post(c,false)){
            for(JSONObject a:queue)Store.put(a,"posted",true);
            Schedule.save(c,root);
        }
        try{Wake.arm(c,Wake.next(root,now,WatchPolicy.background(mode)),false);}catch(RuntimeException e){error(c);}
        if(background&&state>=0)lastSignal=now;
        if(background&&state<0)lastScheduled=now;
        if(!background)Watcher.apply(c,root,true);
        else if(state<0)Watcher.apply(c,root,false);
        return count;
      }
    }
    @Override public boolean onStartJob(JobParameters params){
        new Thread(()->{boolean retry=false;try{background(this,-1);}catch(Exception e){error(this);retry=true;}finally{jobFinished(params,retry);}},"nexo-periodic").start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){return true;}
}
