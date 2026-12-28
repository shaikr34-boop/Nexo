package com.nexo.life;

final class SmoothPolicy {
    static float choose(float best,float hz){
        return hz>best && hz<=120.5f && hz>60.5f ? hz : best;
    }
    static boolean within(int mask,int from,int until,int minute,int day){
        if(from!=until && (from<until ? minute<from || minute>until : minute>until && minute<from))return false;
        int index=day-1;
        if(from>until && minute<=until)index=(index+6)%7;
        return (mask&(1<<index))!=0;
    }
    static boolean match(boolean any,int w,int p,int b,int t,int a,int s){
        if(!any || Conditions.mask(w,p,b,a)==0)return Conditions.matches(w,p,b,t,a,s);
        return w!=0&&Conditions.matches(w,0,0,t,0,s)
            || p!=0&&Conditions.matches(0,p,0,t,0,s)
            || b!=0&&Conditions.matches(0,0,b,t,0,s)
            || a!=0&&Conditions.matches(0,0,0,t,a,s);
    }
}
