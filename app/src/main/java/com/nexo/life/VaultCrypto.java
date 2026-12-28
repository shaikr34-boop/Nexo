package com.nexo.life;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Versioned, authenticated binary envelopes. Never store or log passwords. */
final class VaultCrypto {
    static final byte[] LOCAL_MAGIC={'N','X','V',1};
    static final byte[] BACKUP_MAGIC={'N','X','B',1};
    static final int IV=12,SALT=16,TAG=128,ITERATIONS=600000;
    static final SecureRandom RAND=new SecureRandom();
    static byte[] random(int n){byte[] b=new byte[n];RAND.nextBytes(b);return b;}
    static boolean hasMagic(byte[] data,byte[] magic){if(data.length<magic.length)return false;for(int i=0;i<magic.length;i++)if(data[i]!=magic[i])return false;return true;}
    static byte[] join(byte[]... parts){int n=0;for(byte[] part:parts)n=Math.addExact(n,part.length);ByteBuffer b=ByteBuffer.allocate(n);for(byte[] part:parts)b.put(part);return b.array();}
    static byte[] encryptLocal(byte[] data,SecretKey key)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
        byte[] iv=c.getIV();if(iv.length!=IV)throw new IllegalStateException("Unexpected IV");
        byte[] header=join(LOCAL_MAGIC,iv);
        c.updateAAD(header);return join(header,c.doFinal(data));
    }
    static byte[] decryptLocal(byte[] blob,SecretKey key)throws Exception{
        if(!hasMagic(blob,LOCAL_MAGIC)||blob.length<LOCAL_MAGIC.length+IV+TAG/8)throw new IllegalArgumentException("Invalid vault");
        int h=LOCAL_MAGIC.length+IV;
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(TAG,Arrays.copyOfRange(blob,LOCAL_MAGIC.length,h)));
        c.updateAAD(blob,0,h);return c.doFinal(blob,h,blob.length-h);
    }
    static SecretKeySpec derive(char[] password,byte[] salt)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,256);
        byte[] keyBytes=null;
        try{keyBytes=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();return new SecretKeySpec(keyBytes,"AES");}
        finally{spec.clearPassword();if(keyBytes!=null)Arrays.fill(keyBytes,(byte)0);}
    }
    static byte[] encryptBackup(byte[] data,char[] password)throws Exception{
        if(password.length<12)throw new IllegalArgumentException("Use at least 12 characters");
        byte[] salt=random(SALT),iv=random(IV),header=join(BACKUP_MAGIC,salt,iv);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,derive(password,salt),new GCMParameterSpec(TAG,iv));
        c.updateAAD(header);return join(header,c.doFinal(data));
    }
    static byte[] decryptBackup(byte[] blob,char[] password)throws Exception{
        int offset=BACKUP_MAGIC.length+SALT,h=offset+IV;
        if(!hasMagic(blob,BACKUP_MAGIC)||blob.length<h+TAG/8)throw new IllegalArgumentException("Not a Nexo encrypted backup");
        byte[] salt=Arrays.copyOfRange(blob,BACKUP_MAGIC.length,offset),iv=Arrays.copyOfRange(blob,offset,h);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,derive(password,salt),new GCMParameterSpec(TAG,iv));
        c.updateAAD(blob,0,h);return c.doFinal(blob,h,blob.length-h);
    }
}
