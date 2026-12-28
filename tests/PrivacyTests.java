package com.nexo.life;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class PrivacyTests {
    static int n=0;
    static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
    interface Throwing{void run()throws Exception;}
    static void rejected(Throwing f,String label){boolean reject=false;try{f.run();}catch(Exception e){reject=true;}check(reject,label);}
    public static void main(String[] args)throws Exception{
        byte[] raw="{\"schema\":1,\"secret\":\"Private memory about my apartment\"}".getBytes(StandardCharsets.UTF_8);
        KeyGenerator gen=KeyGenerator.getInstance("AES");gen.init(256);SecretKey key=gen.generateKey(),other=gen.generateKey();
        byte[] local=VaultCrypto.encryptLocal(raw,key),local2=VaultCrypto.encryptLocal(raw,key);
        check(Arrays.equals(raw,VaultCrypto.decryptLocal(local,key)),"Local authenticated encryption round trip");
        check(!Arrays.equals(local,local2),"Local encryption fresh IV");
        check(!new String(local,StandardCharsets.ISO_8859_1).contains("Private memory"),"Local file contains no recognizable plaintext");
        rejected(()->VaultCrypto.decryptLocal(local,other),"Wrong local key rejected");
        byte[] tampered=local.clone();tampered[tampered.length-1]^=1;
        rejected(()->VaultCrypto.decryptLocal(tampered,key),"Local ciphertext tampering rejected");
        rejected(()->VaultCrypto.decryptLocal(Arrays.copyOf(local,8),key),"Truncated local file rejected");
        char[] pass="my-strong-private-backup-passphrase".toCharArray();
        byte[] backup=VaultCrypto.encryptBackup(raw,pass),backup2=VaultCrypto.encryptBackup(raw,pass);
        check(Arrays.equals(raw,VaultCrypto.decryptBackup(backup,pass)),"Password-protected backup round trip");
        check(!Arrays.equals(backup,backup2),"Backup fresh salt and IV");
        check(!new String(backup,StandardCharsets.ISO_8859_1).contains("Private memory"),"Backup contains no recognizable plaintext");
        rejected(()->VaultCrypto.decryptBackup(backup,"incorrect-passphrase".toCharArray()),"Wrong password rejected");
        byte[] bad=backup.clone();bad[5]^=1;
        rejected(()->VaultCrypto.decryptBackup(bad,pass),"Modified backup header rejected");
        byte[] bad2=backup.clone();bad2[bad2.length-2]^=1;
        rejected(()->VaultCrypto.decryptBackup(bad2,pass),"Modified backup ciphertext rejected");
        rejected(()->VaultCrypto.decryptBackup(raw,pass),"Legacy plaintext is not accepted as encrypted backup");
        rejected(()->VaultCrypto.encryptBackup(raw,"short".toCharArray()),"Short export password rejected");
        Arrays.fill(pass,'\0');
        System.out.println(n+" privacy tests passed.");
    }
}
