package com.nexo.life;
public class ConditionTests {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("Condition test "+(count+1));count++;}
    public static void main(String[] args){
        check(Conditions.mask(0,0,0,0)==0);
        check(Conditions.mask(2,2,1,4)==15);
        check(Conditions.mask(0,0,1,0)==4);
        check(Conditions.mask(0,0,0,2)==8);
        check(Conditions.percent(5,10)==50);
        check(Conditions.percent(-1,100)==-1);
        check(Conditions.percent(75,0)==-1);
        check(Conditions.percent(101,100)==-1);
        for(int pct:new int[]{-1,0,19,20,21,99,100}){
            int state=Conditions.encode(true,false,pct,16);
            check(Conditions.level(state)==pct);
            check(Conditions.matches(1,2,1,20,2,state)==(pct>=0&&pct<=20));
            check(Conditions.matches(1,2,2,20,2,state)==(pct>=20));
            check(!Conditions.matches(2,2,0,0,2,state));
            check(!Conditions.matches(1,1,0,0,2,state));
        }
        for(int flags:new int[]{0,8,16,24}){
            int state=Conditions.encode(false,true,90,flags);
            check(Conditions.matches(2,1,0,0,1,state)==((flags&8)!=0));
            check(Conditions.matches(2,1,0,0,2,state)==((flags&16)!=0));
            check(Conditions.matches(2,1,0,0,3,state)==(flags!=0));
            check(Conditions.matches(2,1,0,0,4,state)==(flags==0));
        }
        boolean previous=false;int fired=0;
        for(int p:new int[]{30,25,20,18,16,27,20,19}){
            boolean match=Conditions.matches(0,0,1,20,0,Conditions.encode(false,false,p,0));
            if(RuleLogic.shouldFire(match,previous,false,"today","today"))fired++;
            previous=match;
        }
        check(fired==2);
        System.out.println(count+" device condition tests passed.");
    }
}
