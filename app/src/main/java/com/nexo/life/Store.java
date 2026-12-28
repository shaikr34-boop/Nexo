package com.nexo.life;

import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Store {
    static final String[] KEYS={"memories","rules","fixes","plans","alerts"};
    static JSONObject obj(Object... kv){ JSONObject o=new JSONObject(); try{for(int i=0;i<kv.length;i+=2)o.put((String)kv[i],kv[i+1]);}catch(JSONException e){throw new IllegalArgumentException(e);} return o;}
    static void put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(JSONException e){throw new IllegalArgumentException(e);}}
    static JSONArray arr(JSONObject o,String k){JSONArray a=o.optJSONArray(k); if(a==null){a=new JSONArray();put(o,k,a);}return a;}
    static List<JSONObject> list(JSONObject o,String k){List<JSONObject> a=new ArrayList<>();JSONArray j=arr(o,k);for(int i=0;i<j.length();i++){JSONObject x=j.optJSONObject(i);if(x!=null)a.add(x);}return a;}
    static JSONObject find(JSONObject o,String key,String id){for(JSONObject x:list(o,key))if(x.optString("id").equals(id))return x;return null;}
    static String id(){return UUID.randomUUID().toString();}
    static JSONObject fresh(){JSONObject o=obj("schema",1);for(String k:KEYS)put(o,k,new JSONArray());return o;}
    static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),"nexo.json"));}
    static synchronized JSONObject read(Context c){
        byte[] blob=null,plain=null;
        try{
            blob=file(c).readFully();
            if(VaultCrypto.hasMagic(blob,VaultCrypto.LOCAL_MAGIC)){
                plain=VaultCrypto.decryptLocal(blob,DeviceVault.key(false));
                return Schedule.merge(c,new JSONObject(new String(plain,StandardCharsets.UTF_8)),blob);
            }
            // Only the known v1 plaintext record is eligible for in-place migration.
            JSONObject old=validate(new String(blob,StandardCharsets.UTF_8));
            write(c,old);
            return old;
        }catch(FileNotFoundException e){return fresh();}
        catch(Exception e){throw new IllegalStateException("Encrypted vault could not be opened. Data was not overwritten.",e);}
        finally{if(blob!=null)Arrays.fill(blob,(byte)0);if(plain!=null)Arrays.fill(plain,(byte)0);}
    }
    static synchronized void write(Context c,JSONObject o){
        AtomicFile f=file(c);FileOutputStream s=null;byte[] plain=null,encrypted=null;
        try{
            plain=o.toString().getBytes(StandardCharsets.UTF_8);
            encrypted=VaultCrypto.encryptLocal(plain,DeviceVault.key(true));
            s=f.startWrite();s.write(encrypted);f.finishWrite(s);Schedule.generation++;s=null;Schedule.save(c,Schedule.project(o,Schedule.revision(encrypted)));
        }catch(Exception e){if(s!=null)f.failWrite(s);throw new IllegalStateException("Unable to save encrypted data",e);}
        finally{if(plain!=null)Arrays.fill(plain,(byte)0);if(encrypted!=null)Arrays.fill(encrypted,(byte)0);}
    }
    static synchronized void destroy(Context c)throws Exception{Schedule.generation++;DeviceVault.destroy();file(c).delete();Schedule.file(c).delete();}
    interface Change{void apply(JSONObject o);}
    static synchronized void update(Context c,Change change){JSONObject o=read(c);String before=o.toString();change.apply(o);if(!before.equals(o.toString()))write(c,o);}
    static void upsert(JSONObject root,String key,JSONObject value){JSONArray a=arr(root,key);for(int i=0;i<a.length();i++)if(value.optString("id").equals(a.optJSONObject(i).optString("id"))){try{a.put(i,value);}catch(JSONException e){throw new IllegalArgumentException(e);}return;}a.put(value);}
    static void delete(JSONObject root,String key,String id){JSONArray a=arr(root,key);for(int i=a.length()-1;i>=0;i--)if(id.equals(a.optJSONObject(i).optString("id")))a.remove(i);}
    static JSONObject validate(String raw)throws Exception{
      JSONObject o=new JSONObject(raw);if(o.optInt("schema")!=1)throw new Exception("Unsupported backup");
      for(String k:KEYS){JSONArray a=o.optJSONArray(k);if(a==null)throw new Exception("Missing "+k);Set<String> ids=new HashSet<>();for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x==null||x.optString("id").isEmpty()||!ids.add(x.optString("id")))throw new Exception("Invalid "+k+" record");}}
      for(JSONObject p:list(o,"plans")){if(p.optLong("start",0)<=0||p.optInt("duration",0)<1||p.optInt("duration")>1440)throw new Exception("Invalid plan time");String parent=p.optString("parent"); Set<String> seen=new HashSet<>();seen.add(p.optString("id"));while(!parent.isEmpty()){if(!seen.add(parent))throw new Exception("Circular plan dependency");JSONObject n=find(o,"plans",parent);if(n==null)throw new Exception("Missing plan dependency");parent=n.optString("parent");}}
      return o;
    }
}
