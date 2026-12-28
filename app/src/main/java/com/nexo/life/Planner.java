package com.nexo.life;
import java.util.*;

final class Planner {
    static final long MIN=60000L;
    static class Event {
        String id,title,parent;long start;int duration;boolean done;
        Event(String id,String title,String parent,long start,int duration,boolean done){this.id=id;this.title=title;this.parent=parent;this.start=start;this.duration=duration;this.done=done;}
        long end(){return start+duration*MIN;}
    }
    static Map<String,Integer> countLinks(List<Event> events){
        Map<String,String> parents=new HashMap<>();
        Map<String,Integer> result=new HashMap<>();
        for(Event e:events)parents.put(e.id,e.parent);
        for(Event e:events)if(!e.done){
            String parent=e.parent;
            for(int hops=0;!parent.isEmpty()&&!parent.equals(e.id)&&hops<events.size();hops++){
                result.put(parent,result.getOrDefault(parent,0)+1);
                parent=parents.getOrDefault(parent,"");
            }
        }
        return result;
    }
    static boolean dependsOn(List<Event> events,String child,String ancestor){Set<String>s=new HashSet<>();String x=child;while(!x.isEmpty()&&s.add(x)){if(x.equals(ancestor))return true;String next="";for(Event e:events)if(e.id.equals(x)){next=e.parent;break;}x=next;}return false;}
    static Map<String,Long> shift(List<Event> events,String id,long newStart){Map<String,Long> moved=new LinkedHashMap<>();Event base=null;for(Event e:events)if(e.id.equals(id))base=e;if(base==null)return moved;long delta=newStart-base.start;moved.put(id,newStart);for(Event e:events)if(!e.id.equals(id)&&!e.done&&dependsOn(events,e.id,id))moved.put(e.id,e.start+delta);return moved;}
    static List<String> conflicts(List<Event> events,Map<String,Long> shifted){List<String> result=new ArrayList<>();for(int i=0;i<events.size();i++){Event a=events.get(i);if(a.done)continue;long as=shifted.getOrDefault(a.id,a.start); for(int j=i+1;j<events.size();j++){Event b=events.get(j);if(b.done)continue;long bs=shifted.getOrDefault(b.id,b.start);if(as<bs+b.duration*MIN&&bs<as+a.duration*MIN&&(shifted.isEmpty()||shifted.containsKey(a.id)||shifted.containsKey(b.id)))result.add(a.title+" overlaps "+b.title);}
      if(!a.parent.isEmpty())for(Event p:events)if(p.id.equals(a.parent)&&!p.done&&as<shifted.getOrDefault(p.id,p.start)+p.duration*MIN&&(shifted.isEmpty()||shifted.containsKey(a.id)||shifted.containsKey(p.id)))result.add(a.title+" starts before "+p.title+" ends");}
      return result;
    }
    static List<long[]> gaps(List<Event> events,long from,long until){List<Event> ordered=new ArrayList<>(events);ordered.sort(Comparator.comparingLong(e->e.start));List<long[]> gaps=new ArrayList<>();long cursor=from;for(Event e:ordered){if(e.done||e.end()<=cursor||e.start>=until)continue;if(e.start>cursor)gaps.add(new long[]{cursor,Math.min(e.start,until)});cursor=Math.max(cursor,e.end());if(cursor>=until)break;}if(cursor<until)gaps.add(new long[]{cursor,until});return gaps;}
}
