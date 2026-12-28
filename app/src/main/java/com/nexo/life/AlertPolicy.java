package com.nexo.life;
final class AlertPolicy {
    static boolean due(boolean read,long until,long now){
        return !read&&until>0&&until<=now;
    }
    static boolean visible(boolean read,long until,long now){
        return !read&&until<=now;
    }
    static boolean cooldown(long last,int minutes,long now){
        return last>0&&minutes>0&&now>=last&&now-last<minutes*60000L;
    }
    static boolean eligible(boolean background,boolean global,boolean rule){
        return !background||(global&&rule);
    }
    static long snooze(long now,int minutes){
        if(minutes<1||minutes>1440)throw new IllegalArgumentException();
        return Math.addExact(now,minutes*60000L);
    }
}
