package com.nexo.life;
public class AlertTests {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("case "+(count+1));count++;}
    public static void main(String[] args){
        long now=100000000L;
        for(int delay:new int[]{1,5,10,15,30,60}){
            long t=AlertPolicy.snooze(now,delay);
            check(t==now+delay*60000L);
            check(!AlertPolicy.due(false,t,t-1));
            check(AlertPolicy.due(false,t,t));
            check(!AlertPolicy.due(true,t,t));
        }
        check(!AlertPolicy.due(false,0,now));
        check(!AlertPolicy.cooldown(0,60,now));
        check(!AlertPolicy.cooldown(now,0,now));
        check(AlertPolicy.cooldown(now,5,now+299999));
        check(!AlertPolicy.cooldown(now,5,now+300000));
        check(!AlertPolicy.cooldown(now,5,now-1));
        for(int i=0;i<8;i++){
            boolean bg=(i&1)!=0,global=(i&2)!=0,rule=(i&4)!=0;
            check(AlertPolicy.eligible(bg,global,rule)==(!bg||i==7));
        }
        boolean rejected=false;try{AlertPolicy.snooze(now,-1);}catch(IllegalArgumentException e){rejected=true;}check(rejected);
        System.out.println(count+" alert policy tests passed.");
    }
}
