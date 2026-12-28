package com.nexo.life;
import android.content.Context;
import android.util.AtomicFile;
import android.util.Base64;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.json.*;

// The encrypted schedule carries only identifiers, timing, and delivery state.
// Bind it to the randomized header of the corresponding full vault revision.
final class Schedule {
    static volatile long generation;
    static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"schedule.bin"));}
    static String revision(byte[] bytes){return Base64.encodeToString(bytes,0,16,Base64.NO_WRAP);}
    static JSONObject project(JSONObject full,String version){
        JSONObject out=Store.obj("revision",version);
        copy(full,out,"rules","id enabled onceAt background cooldown wifi charging wifiMode powerMode batteryMode threshold audioMode any days weekdays from until daily matched last lastDay");
        copy(full,out,"plans","id start lead done sentAt");
        copy(full,out,"alerts","id rule plan time read posted snooze completed timer");
        return out;
    }
    static void copy(JSONObject full,JSONObject out,String kind,String keys){
        JSONArray list=Store.arr(out,kind);
        for(JSONObject x:Store.list(full,kind)){
            JSONObject y=new JSONObject();
            for(String k:keys.split(" "))if(x.has(k))Store.put(y,k,x.opt(k));
            list.put(y);
        }
    }
    static void save(Context c,JSONObject obj){
        AtomicFile f=file(c);FileOutputStream s=null;
        byte[] plain=obj.toString().getBytes(StandardCharsets.UTF_8);
        try{
            byte[] blob=VaultCrypto.encryptLocal(plain,DeviceVault.key(false));
            s=f.startWrite();s.write(blob);f.finishWrite(s);generation++;
        }catch(Exception e){if(s!=null)f.failWrite(s);throw new IllegalStateException(e);}
        finally{Arrays.fill(plain,(byte)0);}
    }
    static JSONObject get(Context c,String version)throws Exception{
        byte[] plain=null;
        try{
            plain=VaultCrypto.decryptLocal(file(c).readFully(),DeviceVault.key(false));
            JSONObject obj=new JSONObject(new String(plain,StandardCharsets.UTF_8));
            return version.equals(obj.optString("revision"))?obj:null;
        }catch(FileNotFoundException missing){return null;}
        finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
    }
    static JSONObject background(Context c){
        byte[] header=new byte[16];
        try(DataInputStream in=new DataInputStream(Store.file(c).openRead())){
            in.readFully(header);
            if(!VaultCrypto.hasMagic(header,VaultCrypto.LOCAL_MAGIC))return null;
            return get(c,revision(header));
        }catch(FileNotFoundException missing){return null;}
        catch(Exception e){throw new IllegalStateException(e);}
    }
    static JSONObject merge(Context c,JSONObject full,byte[] blob)throws Exception{
        String version=revision(blob);JSONObject state=get(c,version);
        if(state==null){save(c,project(full,version));return full;}
        for(String kind:new String[]{"rules","plans"}){
            for(JSONObject y:Store.list(state,kind)){
                JSONObject x=Store.find(full,kind,y.optString("id"));if(x==null)continue;
                for(String k:new String[]{"matched","last","lastDay","sentAt"})if(y.has(k))Store.put(x,k,y.opt(k));
            }
        }
        for(JSONObject y:Store.list(state,"alerts")){
            JSONObject old=Store.find(full,"alerts",y.optString("id"));
            JSONObject source=y.has("rule")?Store.find(full,"rules",y.optString("rule")):Store.find(full,"plans",y.optString("plan"));
            Store.put(y,"title",old!=null?old.optString("title"):source!=null?source.optString("title"):"Reminder");
        }
        Store.put(full,"alerts",Store.arr(state,"alerts"));return full;
    }
}
