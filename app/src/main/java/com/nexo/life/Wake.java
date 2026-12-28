package com.nexo.life;
import android.content.*;
import android.app.*;
import android.os.Build;
import org.json.JSONObject;
public final class Wake extends BroadcastReceiver {
    static boolean exact(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static PendingIntent token(Context c,boolean test){
        Intent i=new Intent(c,Wake.class).setAction(test?"com.nexo.TEST":"com.nexo.CHECK");
        return PendingIntent.getBroadcast(c,test?502:501,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void arm(Context c,long at,boolean test){
        AlarmManager am=c.getSystemService(AlarmManager.class);
        PendingIntent pi=token(c,test);
        if(at==Long.MAX_VALUE){am.cancel(pi);return;}
        if(exact(c))try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);return;}catch(SecurityException ignored){}
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
    }
    static long next(JSONObject root,long now,boolean rules){
        long at=Long.MAX_VALUE;
        for(JSONObject r:Store.list(root,"rules"))if(r.optBoolean("enabled",true)&&r.optBoolean("background",true)){
            if(r.has("onceAt")){
                long due=r.optLong("onceAt");
                if(r.optLong("last")==0&&due>0)at=Math.min(at,Math.max(now+1000,due));
                continue;
            }
            if(!rules)continue;
            int start=r.optInt("from"),end=r.optInt("until",1439);
            at=Math.min(at,Timing.next(now,start));
            if(start!=end)at=Math.min(at,Timing.next(now,(end+1)%1440));
            if(r.optBoolean("daily")||r.optBoolean("weekdays")||r.optInt("days",127)!=127)at=Math.min(at,Timing.next(now,0));
        }
        for(JSONObject a:Store.list(root,"alerts")){
            long until=a.optLong("snooze");
            if(!a.optBoolean("read")&&until>now)at=Math.min(at,until);
        }
        for(JSONObject p:Store.list(root,"plans")){
            int lead=p.optInt("lead",-1);
            long due=Timing.due(p.optLong("start"),lead);
            if(!p.optBoolean("done")&&lead>=0&&due>now&&p.optLong("sentAt")!=due)at=Math.min(at,due);
        }
        return at;
    }
    @Override public void onReceive(Context c,Intent intent){
        PendingResult result=goAsync();
        new Thread(()->{
            try{
                if("com.nexo.TEST".equals(intent.getAction()))RuleJob.post(c,true);
                else{RuleJob.schedule(c);RuleJob.background(c,-1);}
            }catch(Exception e){RuleJob.error(c);}
            finally{result.finish();}
        },"nexo-wake").start();
    }
}
