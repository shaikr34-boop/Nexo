package com.nexo.life;

final class Gesture {
    static boolean horizontal(float x,float y,float slop){
        return Math.abs(x)>slop*1.6f && Math.abs(x)>1.8f*Math.abs(y);
    }
    static int direction(float x,float width,float density,long millis){
        float distance=Math.abs(x);
        if(distance<Math.min(width*.23f,112*density) &&
           !(distance>=42*density && distance/Math.max(1,millis)>.55f*density))return 0;
        return x<0?1:-1;
    }
    // Damped spring with unit endpoint and a small overshoot.
    static float spring(float t){
        if(t<=0)return 0;if(t>=1)return 1;
        return (float)(1-Math.exp(-7.5*t)*(Math.cos(7*t)+7.5/7*Math.sin(7*t)));
    }
}
