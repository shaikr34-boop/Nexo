package com.nexo.life;
import java.util.*;
import java.time.*;
public final class OnceTests {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("One-time case "+(n+1));n++;}
    static long at(String value){return LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();}
    static void expect(String sentence,long now,long target){
        Once result=Once.parse(sentence,now);
        check(result!=null&&result.at==target&&result.title.equals("Call home"));
        check(QuickRule.parse(sentence)==null);
    }
    public static void main(String[] args){
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
        long now=at("2026-12-31T15:37:23");
        expect("Remind me to Call home in 20 minutes",now,now+1200000);
        expect("Call home in 1 hour",now,now+3600000);
        expect("Call home in 1 day",now,now+86400000);
        expect("Call home tomorrow at 9 am",now,at("2027-01-01T09:00"));
        expect("Call home at 12 am tomorrow",now,at("2027-01-01T00:00"));
        expect("Call home at 23:59 today",now,at("2026-12-31T23:59"));
        expect("Call home once at 12:30 pm",now,at("2027-01-01T12:30"));
        expect("Call home at 5 pm once",now,at("2026-12-31T17:00"));
        for(String s:new String[]{"Call today at 3 pm","Call at 1 am today","Call in 0 mins","Call in 366 days","Call tomorrow at 24:00","Call tomorrow at 2:61","Call today at 13 pm","Call tomorrow at 11","Call every Friday in 5 minutes","Call when charging in 5 minutes","Call in 5 minutes at 2 pm","Call tomorrow at 9 am daily","Call tomorrow today at 6 pm","Remind me to in 2 hours","Call tomorrow at 0 am"}){
            check(Once.parse(s,now)==null&&QuickRule.parse(s)==null);
        }
        long spring=at("2027-03-13T18:00");
        check(Once.parse("Call home tomorrow at 2:30 am",spring)==null);
        expect("Call home tomorrow at 3:30 am",spring,at("2027-03-14T03:30"));
        expect("Call home in 1 day",spring,at("2027-03-14T18:00"));
        expect("Call home in 24 hours",spring,at("2027-03-14T19:00"));
        for(int i=0;i<1440;i++){
            String clock=String.format(Locale.ROOT,"%02d:%02d",i/60,i%60);
            expect("Call home tomorrow at "+clock,now,at("2027-01-01T"+clock));
        }
        for(boolean bg:new boolean[]{true,false})for(boolean allow:new boolean[]{true,false}){
            check(!Once.due(now,0,true,bg,allow,now-1));
            check(Once.due(now,0,true,bg,allow,now)==(!bg||allow));
            check(!Once.due(now,now,true,bg,allow,now+1));
            check(!Once.due(now,0,false,bg,allow,now));
        }
        System.out.println(n+" one-time checks passed");
    }
}
