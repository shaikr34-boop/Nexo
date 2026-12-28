package com.nexo.life;
import android.app.Activity;
import android.animation.ValueAnimator;
import android.os.*;
import android.view.*;
import android.view.animation.PathInterpolator;

// Window hint only. No forced mode switch, timer-driven animation or idle render loop.
final class Motion {
    private final Activity owner;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final PathInterpolator ease=new PathInterpolator(.2f,0f,0f,1f);
    private final Runnable release=()->hint(0);
    private boolean touching,boosted;
    Motion(Activity activity){owner=activity;}
    int style=2,haptic=2;
    boolean enabled(){return style!=0&&ValueAnimator.areAnimatorsEnabled();}
    void feedback(View v){
        if(haptic!=0)v.performHapticFeedback(haptic==1?HapticFeedbackConstants.CLOCK_TICK:HapticFeedbackConstants.VIRTUAL_KEY);
    }
    private void hint(float rate){
        Window window=owner.getWindow();
        WindowManager.LayoutParams attrs=window.getAttributes();
        boosted=rate>0;
        if(attrs.preferredRefreshRate!=rate){
            attrs.preferredRefreshRate=rate;
            window.setAttributes(attrs);
        }
    }
    private float target(){
        if(owner.getSystemService(PowerManager.class).isPowerSaveMode())return 0;
        Display d=owner.getWindowManager().getDefaultDisplay();
        Display.Mode current=d.getMode();
        float best=0;
        for(Display.Mode mode:d.getSupportedModes()){
            if(mode.getPhysicalWidth()==current.getPhysicalWidth() &&
               mode.getPhysicalHeight()==current.getPhysicalHeight())
                best=SmoothPolicy.choose(best,mode.getRefreshRate());
        }
        return best;
    }
    void touch(int action){
        if(action==MotionEvent.ACTION_DOWN){
            touching=true;
            main.removeCallbacks(release);
            if(!boosted)hint(target());
        }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            touching=false;
            moving();
        }
    }
    void moving(){
        if(boosted&&!touching){
            main.removeCallbacks(release);
            main.postDelayed(release,1400);
        }
    }
    void pause(){
        main.removeCallbacks(release);
        touching=false;
        if(boosted)hint(0);
    }
    void enter(View page,int offset){
        page.animate().cancel();
        page.setTranslationX(0);page.setAlpha(1);
        if(offset==0||!enabled())return;
        if(style==1){page.setAlpha(.88f);page.animate().alpha(1).setDuration(135).setInterpolator(ease).start();return;}
        page.setTranslationX(offset);page.setAlpha(.82f);
        page.animate().translationX(0).alpha(1).setDuration(310).setInterpolator(Gesture::spring).start();
    }
    void press(View button){
        button.setOnTouchListener((v,e)->{
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
                boolean down=a==MotionEvent.ACTION_DOWN;
                float scale=down?.965f:1f;
                v.animate().cancel();
                if(enabled()&&style==2)
                    v.animate().scaleX(scale).scaleY(scale).setDuration(down?85:260).setInterpolator(down?ease:Gesture::spring).start();
                else {v.setScaleX(1);v.setScaleY(1);}
            }
            return false;
        });
    }
}
