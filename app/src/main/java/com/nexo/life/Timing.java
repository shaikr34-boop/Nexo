package com.nexo.life;
import java.util.Calendar;

final class Timing {
    static long next(long now, int minute) {
        Calendar c=Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY,minute/60);
        c.set(Calendar.MINUTE,minute%60);
        c.set(Calendar.SECOND,0);
        c.set(Calendar.MILLISECOND,0);
        if(c.getTimeInMillis()<=now)c.add(Calendar.DATE,1);
        return c.getTimeInMillis();
    }
    static long due(long start,int lead){return start-lead*60000L;}
    static boolean planDue(long now,long start,int lead,long sent,boolean done){
        long target=due(start,lead);
        return !done&&lead>=0&&sent!=target&&now>=target&&now<start+15*60000L;
    }
    static boolean pending(boolean read,boolean posted,long age){
        return !read&&!posted&&age>=0&&age<86400000L;
    }
}
