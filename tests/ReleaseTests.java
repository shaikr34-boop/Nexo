package com.nexo.life;
public class ReleaseTests {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Release test "+(n+1));n++;}
    static void rule(String s,String title,int start,int mask,int wifi,int power){
        QuickRule r=QuickRule.parse(s);
        check(r!=null&&r.title.equals(title)&&r.start==start&&r.days==mask&&r.wifi==wifi&&r.power==power);
    }
    public static void main(String[] args){
        rule("Stretch at 7 pm on weekdays","Stretch",1140,62,0,0);
        rule("Sync files when Wi-Fi connects","Sync files",0,127,1,0);
        rule("Check laundry when unplugged","Check laundry",0,127,0,2);
        rule("Remind me to read at 12 am","read",0,127,0,0);
        rule("Read every Friday at 12:45pm","Read",765,32,0,0);
        rule("Train at 23:58 on weekends","Train",1438,65,0,0);
        rule("Backup when I connect to wifi on Mondays","Backup",0,2,1,0);
        rule("Sync when Wi-Fi disconnects at 10:00","Sync",600,127,2,0);
        rule("Journal at 9 PM when plugged in every day","Journal",1260,127,0,1);
        rule("  Run   at 06:45 daily.  ","Run",405,127,0,0);
        for(int i=0;i<7;i++)rule("Call on "+QuickRule.DAY[i]+" at 1 am","Call",60,1<<i,0,0);
        for(String bad:new String[]{"","Buy milk","Read today at 8 pm","Read tomorrow at 8 pm","Call at 24:00","Run at 12:60","Run at 23:59","Run at 11:59 pm","Run at 7","Run at 0 pm","Run at 13 AM","Run at 6 pm at 7 pm","Read at 6 pm weekdays weekends","Call when plugged in when unplugged","Call at 9:00 on Tuesday and Thursday","Remind me to at 8 pm","Play when on campus","Run once at 09:00"})check(QuickRule.parse(bad)==null);
        check(!Gesture.horizontal(8,0,8));check(!Gesture.horizontal(21,18,8));check(Gesture.horizontal(-60,8,8));
        check(Gesture.direction(-100,400,1,500)==1);check(Gesture.direction(100,400,1,500)==-1);
        check(Gesture.direction(50,400,1,80)==-1);check(Gesture.direction(50,400,1,250)==0);
        check(Gesture.direction(-15,400,1,10)==0);check(Gesture.direction(-140,1200,3,80)==1);
        check(Gesture.spring(0)==0 && Gesture.spring(1)==1);
        for(int i=0;i<=120;i++){
            float v=Gesture.spring(i/120f);check(v>=0&&v<1.05f);
        }
        System.out.println(n+" gesture and quick reminder checks passed");
    }
}
