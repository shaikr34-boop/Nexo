package com.nexo.life;

import android.app.*;
import android.content.*;
import android.net.*;
import android.media.*;
import android.os.*;
import org.json.JSONObject;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class Watcher extends Service {
    static final String STATUS="nexo_monitor";
    static final String STOP="com.nexo.life.STOP_WATCH";
    static volatile int listening;
    static int mode(Context c){return RuleJob.health(c).getInt("monitorMode",0);}
    static int mask(JSONObject root){return mask(root,true);}
    static int mask(JSONObject root,boolean background){
        int mask=0;
        for(JSONObject r:Store.list(root,"rules"))if(!background||r.optBoolean("background",true))mask|=DeviceSignals.mask(r);
        return mask;
    }
    static void apply(Context c,JSONObject root,boolean userVisible){
        int m=mode(c),bits=mask(root);
        if(!WatchPolicy.live(m,bits)||!RuleJob.allowed(c)){
            RuleJob.health(c).edit().remove("liveBits").apply();
            c.stopService(new Intent(c,Watcher.class));
        }else if(userVisible&&listening!=bits&&RuleJob.allowed(c)){
            try{c.startForegroundService(new Intent(c,Watcher.class).putExtra("bits",bits));}
            catch(RuntimeException e){RuleJob.error(c);}
        }
        RuleJob.configure(c,WatchPolicy.periodic(m,bits,listening==bits));
    }
    final Handler main=new Handler(Looper.getMainLooper());
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    volatile boolean stopped;
    boolean net,power,audio;
    int previous=-1;
    final Runnable check=()->{
        if(stopped||mode(this)!=WatchPolicy.LIVE)return;
        int bits=listening;
        int state=DeviceSignals.sample(this,bits);
        if(state==previous)return;
        previous=state;
        executor.execute(()->{
            try{if(!stopped&&listening==bits&&mode(this)==WatchPolicy.LIVE)RuleJob.background(this,state);}
            catch(Exception e){RuleJob.error(this);main.post(()->previous=-1);}
        });
    };
    void changed(){main.removeCallbacks(check);main.postDelayed(check,350);}
    final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
        public void onAvailable(Network n){changed();}
        public void onLost(Network n){changed();}
        public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){changed();}
    };
    final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){changed();}
    };
    final AudioDeviceCallback audioEvents=new AudioDeviceCallback(){
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] devices){changed();}
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] devices){changed();}
    };
    void detach(){
        if(audio){getSystemService(AudioManager.class).unregisterAudioDeviceCallback(audioEvents);audio=false;}
        if(net){getSystemService(ConnectivityManager.class).unregisterNetworkCallback(callback);net=false;}
        if(power){unregisterReceiver(receiver);power=false;}
        main.removeCallbacks(check);
        listening=0;
    }
    Notification status(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel(STATUS,"Background monitor",NotificationManager.IMPORTANCE_LOW);
        ch.setSound(null,null);ch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);nm.createNotificationChannel(ch);
        PendingIntent open=PendingIntent.getActivity(this,702,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,703,new Intent(this,Watcher.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,STATUS).setSmallIcon(R.drawable.notify_mark)
             .setContentTitle("Nexo · Live monitoring").setContentText("Checking local reminder conditions")
             .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setVisibility(Notification.VISIBILITY_SECRET)
             .setLocalOnly(true).setContentIntent(open).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"Turn off",stop).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        boolean stop=intent!=null&&STOP.equals(intent.getAction());
        if(stop)RuleJob.health(this).edit().putInt("monitorMode",0).remove("liveBits").apply();
        int bits=intent==null?RuleJob.health(this).getInt("liveBits",0):intent.getIntExtra("bits",0);
        if(stop||!WatchPolicy.live(mode(this),bits)||!RuleJob.allowed(this)){
            if(stop){RuleJob.configure(this,false);new Thread(()->{try{RuleJob.background(this,-1);}catch(Exception e){RuleJob.error(this);}}).start();}
            stopSelf();return START_NOT_STICKY;
        }
        try{
            startForeground(701,status());
            detach();previous=-1;
            if((bits&1)!=0){
                NetworkRequest request=new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
                getSystemService(ConnectivityManager.class).registerNetworkCallback(request,callback,main);net=true;
            }
            if((bits&8)!=0){getSystemService(AudioManager.class).registerAudioDeviceCallback(audioEvents,main);audio=true;}
            if((bits&6)!=0){
                IntentFilter f=new IntentFilter();
                if((bits&2)!=0){f.addAction(Intent.ACTION_POWER_CONNECTED);f.addAction(Intent.ACTION_POWER_DISCONNECTED);}
                if((bits&4)!=0)f.addAction(Intent.ACTION_BATTERY_CHANGED);
                if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,f);
                power=true;
            }
            listening=bits;RuleJob.health(this).edit().putInt("liveBits",bits).apply();
            RuleJob.configure(this,false);changed();return START_STICKY;
        }catch(RuntimeException e){RuleJob.error(this);stopSelf();return START_NOT_STICKY;}
    }
    @Override public void onDestroy(){
        stopped=true;detach();executor.shutdownNow();
        if(mode(this)==WatchPolicy.LIVE&&RuleJob.health(this).getInt("liveBits",0)!=0)RuleJob.configure(this,true);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
