package com.nexo.life;

// UI modes use 0 for any, 1 for connected and 2 for disconnected.
final class Conditions {
    static int mask(int wifi,int power,int battery,int audio){
        return (wifi==0?0:1)|(power==0?0:2)|(battery==0?0:4)|(audio==0?0:8);
    }
    static int percent(int level,int scale){
        return level<0||scale<=0||level>scale?-1:(int)(100L*level/scale);
    }
    static int encode(boolean wifi,boolean power,int percent,int audio){
        return (wifi?1:0)|(power?2:0)|((percent+1)<<8)|audio;
    }
    static int level(int state){return (state>>>8)-1;}
    static boolean matches(int wifi,int power,int battery,int threshold,int audio,int state){
        if(wifi!=0&&((state&1)!=0)!=(wifi==1))return false;
        if(power!=0&&((state&2)!=0)!=(power==1))return false;
        int pct=level(state);
        if(battery!=0&&(pct<0||pct>100||threshold<0||threshold>100))return false;
        if(battery==1&&pct>threshold||battery==2&&pct<threshold)return false;
        switch(audio){
            case 0:return true;
            case 1:return (state&8)!=0;
            case 2:return (state&16)!=0;
            case 3:return (state&24)!=0;
            case 4:return (state&24)==0;
            default:return false;
        }
    }
}
