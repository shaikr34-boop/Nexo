package com.nexo.life;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.*;

final class Once {
    final String title;
    final long at;
    Once(String text,long time){title=text;at=time;}
    static final Pattern REL=Pattern.compile("(?i)^(.+?) in (\\d{1,4}) (min(?:ute)?s?|hours?|hrs?|days?)$");
    static final Pattern CLOCK=Pattern.compile("(?i)^(.+?) (today|tomorrow|once) at (\\d{1,2})(?::(\\d{2}))? *(am|pm)?$");
    static final Pattern RESERVED=Pattern.compile("(?i)\\b(today|tomorrow|once|every|daily|weekdays|weekends|when|tonight|(?:sun|mon|tues|wednes|thurs|fri|satur)days?)\\b|\\bat \\d|\\bin \\d+ (min|hour|day|hr)");
    static boolean due(long at,long last,boolean enabled,boolean background,boolean allowed,long now){
        return at>0&&enabled&&last==0&&now>=at&&(!background||allowed);
    }
    static Once parse(String raw,long now){
        if(raw==null||raw.length()>240)return null;
        String s=raw.trim().replaceAll("\\s+"," ").replaceFirst("(?i)^remind me to ","").replaceFirst("[.!]$","");
        Matcher m=REL.matcher(s);
        Calendar cal=Calendar.getInstance();cal.setTimeInMillis(now);
        if(m.matches()){
            int n=Integer.parseInt(m.group(2));
            char u=m.group(3).toLowerCase(Locale.US).charAt(0);
            if(n==0||n>(u=='d'?365:u=='h'?8760:9999))return null;
            cal.add(u=='d'?Calendar.DATE:u=='h'?Calendar.HOUR_OF_DAY:Calendar.MINUTE,n);
        }else{
            s=s.replaceFirst("(?i) at (\\d{1,2}(?::\\d{2})? *(?:am|pm)?) (today|tomorrow|once)$"," $2 at $1");
            m=CLOCK.matcher(s);
            if(!m.matches())return null;
            int h=Integer.parseInt(m.group(3)),min=m.group(4)==null?0:Integer.parseInt(m.group(4));
            if(m.group(5)!=null){
                if(h<1||h>12)return null;
                h=h%12+(m.group(5).equalsIgnoreCase("pm")?12:0);
            }else if(m.group(4)==null||h>23)return null;
            if(min>59)return null;
            if(m.group(2).equalsIgnoreCase("tomorrow"))cal.add(Calendar.DATE,1);
            cal.setLenient(false);
            cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,min);
            cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);
            try{
                if(cal.getTimeInMillis()<=now&&m.group(2).equalsIgnoreCase("once"))cal.add(Calendar.DATE,1);
                if(cal.getTimeInMillis()<=now)return null;
            }catch(IllegalArgumentException gap){return null;}
        }
        if(RESERVED.matcher(m.group(1)).find())return null;
        return new Once(m.group(1),cal.getTimeInMillis());
    }
}
