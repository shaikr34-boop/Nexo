package com.nexo.life;
import java.util.Calendar;
public class WatchTests {
 static int tests;
 static void check(boolean ok){if(!ok)throw new AssertionError("Monitor case "+(tests+1));tests++;}
 static boolean match(boolean wifi,boolean power,boolean both){
    return RuleLogic.matches(true,true,both,false,0,1439,wifi,power,700,Calendar.MONDAY);
 }
 public static void main(String[] args){
    check(!WatchPolicy.background(0));check(!WatchPolicy.background(9));
    check(WatchPolicy.background(1));check(WatchPolicy.background(2));
    check(!WatchPolicy.live(0,3));check(!WatchPolicy.live(1,3));check(!WatchPolicy.live(2,0));
    check(WatchPolicy.live(2,1));check(WatchPolicy.live(2,2));check(WatchPolicy.live(2,3));
    check(WatchPolicy.mask(false,true,true)==0);check(WatchPolicy.mask(true,true,false)==1);
    check(WatchPolicy.mask(true,false,true)==2);check(WatchPolicy.mask(true,true,true)==3);
    check(!WatchPolicy.periodic(0,3,false));check(!WatchPolicy.periodic(1,0,false));
    check(WatchPolicy.periodic(1,1,false));check(WatchPolicy.periodic(2,1,false));check(!WatchPolicy.periodic(2,1,true));
    int fires=0;boolean prev=false;
    for(boolean wifi:new boolean[]{false,true,true,false,false,true,true}){
        boolean m=match(wifi,false,false);
        if(RuleLogic.shouldFire(m,prev,false,"today","today"))fires++;
        prev=m;
    }
    check(fires==2);check(!match(true,false,true));check(!match(false,true,true));check(match(true,true,true));
    System.out.println(tests+" monitor policy tests passed.");
 }
}
