package com.nexo.life;
import java.util.*;
public class TimingTests {
 static int n;
 static void check(boolean v){if(!v)throw new AssertionError("Failure "+(n+1));n++;}
 public static void main(String[] args){
   TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
   Calendar c=new GregorianCalendar(2026,11,26,10,0,20);
   long now=c.getTimeInMillis(),min=60000L;
   check(Timing.next(now,601)==now+40000);
   check(Timing.next(now,600)==now+1440*min-20000);
   check(Timing.next(now,0)==now+840*min-20000);
   check(Timing.planDue(now,now,0,0,false));
   check(!Timing.planDue(now,now+min,0,0,false));
   check(Timing.planDue(now,now+10*min,10,0,false));
   check(!Timing.planDue(now,now+10*min,10,now,false));
   check(!Timing.planDue(now,now,-1,0,false));
   check(!Timing.planDue(now,now,0,0,true));
   check(!Timing.planDue(now,now-15*min,0,0,false));
   check(Timing.planDue(now,now-14*min,0,0,false));
   check(Timing.planDue(now,now+5*min,5,now-min,false));
   check(Timing.pending(false,false,10*min));
   check(!Timing.pending(false,true,10*min));
   check(!Timing.pending(true,false,10*min));
   check(!Timing.pending(false,false,1440*min));
   check(!Timing.pending(false,false,-1));
   System.out.println(n+" timing tests passed.");
 }
}
