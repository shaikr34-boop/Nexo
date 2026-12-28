package com.nexo.life;
import java.util.*;
public class CoreTests {
  static int tests=0;
  static void check(boolean b,String label){if(!b)throw new AssertionError(label);tests++;System.out.println("PASS "+label);}
  static Planner.Event event(String id,String parent,int mins,int duration,boolean done){return new Planner.Event(id,id,parent,mins*Planner.MIN,duration,done);}
  public static void main(String[] args){
    List<Planner.Event> events=Arrays.asList(event("A","",100,30,false),event("B","A",140,20,false),event("C","B",170,15,false),event("D","",220,30,false),event("E","A",200,10,true));
    check(Planner.dependsOn(events,"C","A"),"Transitive dependency");
    check(!Planner.dependsOn(events,"D","A"),"Independent event");
    Map<String,Long> shifted=Planner.shift(events,"A",150*Planner.MIN);
    check(shifted.size()==3,"Move only base and unfinished descendants");
    check(shifted.get("B")==190*Planner.MIN&&shifted.get("C")==220*Planner.MIN,"Propagate offset across chain");
    check(!shifted.containsKey("E"),"Completed descendant stays put");
    check(Planner.conflicts(events,shifted).contains("C overlaps D"),"New conflict is identified");
    check(Planner.conflicts(events,Collections.emptyMap()).isEmpty(),"Original schedule clear");
    check(Planner.conflicts(events,Collections.singletonMap("B",110*Planner.MIN)).contains("B starts before A ends"),"Dependency order conflict");
    List<long[]> gaps=Planner.gaps(events,100*Planner.MIN,260*Planner.MIN);
    check(gaps.size()==4&&gaps.get(0)[0]==130*Planner.MIN&&gaps.get(0)[1]==140*Planner.MIN,"Gap calculation");
    List<Planner.Event> nested=Arrays.asList(event("X","",100,100,false),event("Y","",120,20,false));
    check(Planner.gaps(nested,100*Planner.MIN,220*Planner.MIN).size()==1,"Overlapping plans merge occupied time");
    check(RuleLogic.matches(true,true,true,false,0,1439,true,true,300,Calendar.MONDAY),"All selected conditions match");
    check(!RuleLogic.matches(true,true,true,false,0,1439,true,false,300,Calendar.MONDAY),"AND requirement blocks missing power");
    check(!RuleLogic.matches(false,false,false,false,0,1439,true,true,300,Calendar.MONDAY),"Disabled rule never matches");
    check(!RuleLogic.matches(true,false,false,false,420,600,true,true,300,Calendar.MONDAY),"Time window excludes early time");
    check(RuleLogic.matches(true,false,false,true,1320,120,false,false,60,Calendar.SATURDAY),"Friday overnight extends into Saturday");
    check(!RuleLogic.matches(true,false,false,true,1320,120,false,false,60,Calendar.MONDAY),"Sunday overnight excluded");
    check(RuleLogic.shouldFire(true,false,false,"today","today"),"First matching transition triggers");
    check(!RuleLogic.shouldFire(true,true,false,"today","today"),"No duplicate while matching");
    check(RuleLogic.shouldFire(true,true,true,"tomorrow","today"),"Daily re-arm");
    check(!RuleLogic.shouldFire(false,false,true,"tomorrow","today"),"No notification when false");
    System.out.println(tests+" tests passed.");
  }
}
