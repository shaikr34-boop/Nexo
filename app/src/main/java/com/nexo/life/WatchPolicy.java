package com.nexo.life;
final class WatchPolicy {
    static final int OFF=0, SAVER=1, LIVE=2;
    static boolean background(int mode){return mode==SAVER||mode==LIVE;}
    static boolean live(int mode,int mask){return mode==LIVE&&mask!=0;}
    static int mask(boolean enabled,boolean wifi,boolean power){
        return enabled?((wifi?1:0)|(power?2:0)):0;
    }
    static boolean periodic(int mode,int mask,boolean listening){
        return background(mode)&&mask!=0&&!(mode==LIVE&&listening);
    }
}
