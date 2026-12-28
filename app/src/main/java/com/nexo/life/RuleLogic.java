package com.nexo.life;
import java.util.Calendar;
final class RuleLogic {
    static boolean matches(boolean enabled,boolean needsWifi,boolean needsPower,boolean weekdays,int start,int end,boolean wifi,boolean power,int minute,int day){
        if(!enabled||(needsWifi&&!wifi)||(needsPower&&!power))return false;
        boolean overnight=start>end;
        boolean within=start==end||(!overnight?minute>=start&&minute<=end:minute>=start||minute<=end);
        if(!within)return false;
        int effectiveDay=overnight&&minute<=end?((day+5)%7)+1:day;
        return !weekdays||(effectiveDay>=Calendar.MONDAY&&effectiveDay<=Calendar.FRIDAY);
    }
    static boolean shouldFire(boolean match,boolean previous,boolean daily,String today,String lastDay){return match&&(!previous||(daily&&!today.equals(lastDay)));}
}
