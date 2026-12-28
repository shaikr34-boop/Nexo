package com.nexo.life;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Parse a small, explicit grammar. Never save or schedule from text alone.
final class QuickRule {
    String title;
    int days=127, start=0, wifi, power;
    boolean timed;
    static final String[] DAY={"sunday","monday","tuesday","wednesday","thursday","friday","saturday"};
    static final Pattern DAYS=Pattern.compile("(?i)\\s+(?:on |every )?(weekdays|weekends|daily|every day|(?:sun|mon|tues|wednes|thurs|fri|satur)days?)$");
    static final Pattern TIME=Pattern.compile("(?i)\\s+at (\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?$");
    static final Pattern DEVICE=Pattern.compile("(?i)\\s+when (?:i |my phone |the phone |it )?(?:(?:connect to |join )wi-?fi|wi-?fi (?:connects|is connected|disconnects|is disconnected)|(?:is )?(?:plugged in|unplugged|charging)|plug in|unplug)$");
    static QuickRule parse(String input){
        if(input==null||input.length()>240)return null;
        String s=input.trim().replaceAll("\\s+"," ").replaceFirst("(?i)^remind me to ","").replaceFirst("[.!]$","");
        QuickRule r=new QuickRule();
        boolean daySet=false;
        while(true){
            Matcher d=DAYS.matcher(s),t=TIME.matcher(s),c=DEVICE.matcher(s);
            if(d.find()){
                if(daySet)return null;
                daySet=true;
                String v=d.group(1).toLowerCase(Locale.US);
                if(v.equals("weekdays"))r.days=62;
                else if(v.equals("weekends"))r.days=65;
                else for(int i=0;i<7;i++)if(v.startsWith(DAY[i]))r.days=1<<i;
                s=s.substring(0,d.start());
            }else if(t.find()){
                if(r.timed)return null;
                int h=Integer.parseInt(t.group(1)), m=t.group(2)==null?0:Integer.parseInt(t.group(2));
                if(m>59||h>23)return null;
                if(t.group(3)!=null){
                    if(h<1||h>12)return null;
                    h=h%12+("pm".equalsIgnoreCase(t.group(3))?12:0);
                }else if(t.group(2)==null)return null;
                // An equal start and end means all day in legacy rules.
                if(h==23&&m==59)return null;
                r.timed=true;r.start=h*60+m;s=s.substring(0,t.start());
            }else if(c.find()){
                if(r.wifi+r.power!=0)return null;
                String v=c.group().toLowerCase(Locale.US).replace("-","");
                if(v.contains("wifi"))r.wifi=v.contains("disconnect")?2:1;
                else r.power=v.contains("unplug")?2:1;
                s=s.substring(0,c.start());
            }else break;
        }
        if(Once.RESERVED.matcher(s).find()||s.trim().isEmpty()||(!r.timed&&r.wifi+r.power==0)||
           Pattern.compile("(?i)\\b(today|tomorrow|tonight|yesterday|once|when|weekdays|weekends|(?:sun|mon|tues|wednes|thurs|fri|satur)days?)\\b|\\bat \\d").matcher(s).find())return null;
        r.title=s;return r;
    }
}
