package com.nexo.life;
import android.content.*;
import android.os.BatteryManager;
import android.media.*;
import java.util.*;
import org.json.JSONObject;

final class DeviceSignals {
    static int wifi(JSONObject r){return r.optInt("wifiMode",r.optBoolean("wifi")?1:0);}
    static int power(JSONObject r){return r.optInt("powerMode",r.optBoolean("charging")?1:0);}
    static int mask(JSONObject r){
        return r.optBoolean("enabled",true)?Conditions.mask(wifi(r),power(r),r.optInt("batteryMode"),r.optInt("audioMode")):0;
    }
    static int sample(Context c,int mask){
        int pct=-1,audio=0;boolean power=false;
        if((mask&6)!=0){
            Intent battery=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(battery!=null){
                if((mask&2)!=0)power=battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
                if((mask&4)!=0)pct=Conditions.percent(battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1));
            }
        }
        if((mask&8)!=0){
            for(AudioDeviceInfo info:c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
                switch(info.getType()){
                    case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                    case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                    case AudioDeviceInfo.TYPE_USB_HEADSET:audio|=8;break;
                    case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                    case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                    case AudioDeviceInfo.TYPE_BLE_HEADSET:
                    case AudioDeviceInfo.TYPE_BLE_SPEAKER:
                    case AudioDeviceInfo.TYPE_HEARING_AID:audio|=16;break;
                }
            }
        }
        return Conditions.encode((mask&1)!=0&&RuleJob.wifi(c),power,pct,audio);
    }
    static int days(JSONObject r){return r.optInt("days",r.optBoolean("weekdays")?62:127);}
    static String dayLabel(int mask){
        if(mask==127)return "Every day";
        if(mask==62)return "Weekdays";
        if(mask==65)return "Weekends";
        String[] labels={"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
        java.util.List<String> parts=new java.util.ArrayList<>();
        for(int i=0;i<7;i++)if((mask&(1<<i))!=0)parts.add(labels[i]);
        return String.join(" ",parts);
    }
    static boolean matches(JSONObject r,int state,int minute,int day){
        return r.optBoolean("enabled",true)&&SmoothPolicy.within(days(r),r.optInt("from",0),r.optInt("until",1439),minute,day)
          &&SmoothPolicy.match(r.optBoolean("any"),wifi(r),power(r),r.optInt("batteryMode"),r.optInt("threshold",20),r.optInt("audioMode"),state);
    }
    static String names(int mask){
        List<String> names=new ArrayList<>();
        if((mask&1)!=0)names.add("Wi-Fi");
        if((mask&2)!=0)names.add("Power");
        if((mask&4)!=0)names.add("Battery");
        if((mask&8)!=0)names.add("Audio");
        return names.isEmpty()?"Idle":String.join(" · ",names);
    }
    static String summary(JSONObject r){
        List<String> labels=new ArrayList<>();
        if(wifi(r)!=0)labels.add(wifi(r)==1?"Wi-Fi connected":"Wi-Fi disconnected");
        if(power(r)!=0)labels.add(power(r)==1?"Plugged in":"Unplugged");
        if(r.optInt("batteryMode")!=0)labels.add("Battery "+(r.optInt("batteryMode")==1?"≤ ":"≥ ")+r.optInt("threshold",20)+"%");
        switch(r.optInt("audioMode")){
            case 1:labels.add("Wired headset");break;
            case 2:labels.add("Bluetooth audio");break;
            case 3:labels.add("Wired or Bluetooth audio");break;
            case 4:labels.add("No wired or Bluetooth audio");break;
        }
        return labels.isEmpty()?"":String.join(r.optBoolean("any")?" OR ":" · ",labels)+"\n";
    }
}
