package com.nexo.life;
import java.util.*;
public class SmoothTests {
    static int count;
    static void check(boolean b){if(!b)throw new AssertionError("Case "+count);count++;}
    public static void main(String[] args){
        float best=0;
        for(float rate:new float[]{60,144,90,119.88f,60,90})best=SmoothPolicy.choose(best,rate);
        check(best==119.88f);
        check(SmoothPolicy.choose(0,60)==0);
        check(SmoothPolicy.choose(90,120)==120);
        check(SmoothPolicy.choose(0,90)==90);
        check(SmoothPolicy.choose(0,165)==0);
        for(int day=1;day<=7;day++)for(int m=0;m<1440;m+=13){
            for(int mask:new int[]{62,127})for(int[] w:new int[][]{{0,1439},{480,600},{1320,300},{300,300}}){
                check(SmoothPolicy.within(mask,w[0],w[1],m,day)==RuleLogic.matches(true,false,false,mask==62,w[0],w[1],false,false,m,day));
            }
        }
        check(SmoothPolicy.within(64,1300,300,300,1));
        check(!SmoothPolicy.within(1,1300,300,300,1));
        check(SmoothPolicy.within(10,480,500,480,4));
        check(!SmoothPolicy.within(10,480,500,480,3));
        int state=Conditions.encode(true,false,30,8);
        check(SmoothPolicy.match(true,1,1,0,0,0,state));
        check(!SmoothPolicy.match(false,1,1,0,0,0,state));
        check(!SmoothPolicy.match(true,2,1,1,20,2,state));
        check(SmoothPolicy.match(true,2,1,1,30,2,state));
        check(SmoothPolicy.match(true,2,1,1,20,1,state));
        check(SmoothPolicy.match(true,0,0,0,0,0,state));
        List<Planner.Event> plans=new ArrayList<>();
        for(int i=0;i<80;i++)plans.add(new Planner.Event(""+i,"",i==0?"":""+((i-1)/2),0,1,i%4==0));
        Map<String,Integer> totals=Planner.countLinks(plans);
        for(Planner.Event p:plans){
            int n=0;
            for(Planner.Event e:plans)if(!e.done&&!e.id.equals(p.id)&&Planner.dependsOn(plans,e.id,p.id))n++;
            check(n==totals.getOrDefault(p.id,0));
        }
        System.out.println(count+" motion, rule and plan checks passed");
    }
}
