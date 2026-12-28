#include <cstdio>
#include <cstdlib>
#include <cmath>
#include <algorithm>
using namespace std;
int mode;
void rot(double &x,double &y,double a){double t=x*cos(a)-y*sin(a);y=x*sin(a)+y*cos(a);x=t;}
double box(double x,double y,double z,double w,double h,double d,double r){
 x=abs(x)-w+r;y=abs(y)-h+r;z=abs(z)-d+r;
 return sqrt(pow(max(0.,x),2)+pow(max(0.,y),2)+pow(max(0.,z),2))+min(0.,max(x,max(y,z)))-r;
}
double scene(double x,double y,double z){
 double d=3;
 if(mode==1){
 rot(x,y,.15);rot(y,z,.53);rot(x,z,.39);
 for(int i=-1;i<=1;i++){double a=x,b=z;rot(a,b,i*.18);d=min(d,box(a,y+i*.34,b,.74,.095,.57,.085));}
 }else if(mode==2){
 rot(x,y,.28);rot(y,z,-.2);
 double r=hypot(x,z);
 d=max(hypot(r,min(0.,y+.08))-.49-.14*pow(max(0.,y+.1),2),y-.39);
 d=min(d,hypot(r-.54,y-.40)-.11);
 d=min(d,hypot(r,y-.515)-.188);d=min(d,hypot(r,y+.61)-.124);
 for(int i=0;i<2;i++){double a=.75+i*.19;d=min(d,max(hypot(hypot(x,y+.04)-a,z)-.048,abs(y+.04)-.25-i*.09));}
 }else if(mode==3){
 rot(x,y,-.27);rot(x,z,.45);rot(y,z,.25);
 double r=hypot(x,y),a=remainder(atan2(y,x),M_PI/4);
 d=max(max(r-.605,.315-r),abs(z)-.145)-.045;
 d=min(d,box(r*cos(a)-.68,r*sin(a),z,.16,.139,.175,.045));
 }else{
 rot(x,y,.07);rot(y,z,.36);rot(x,z,-.39);
 for(int i=-1;i<=1;i++){double h=.48+i*.19;d=min(d,box(x-i*.50,y-.5+h,z,.21,h,.36,.095));}
 }
 return d;
}
int main(int argc,char**v){
 mode=atoi(v[1]);bool light=argc>2;
 for(int j=0;j<600;j++)for(int i=0;i<600;i++){
 double x=(i-300)/261.,y=(j-300)/261.,z=2;
 for(int n=0;n<100;n++){double t=scene(x,y,z);if(t<.0002||z< -2)break;z-=t*.72;}
 if(z< -2||scene(x,y,z)>.002){putchar(0);putchar(0);continue;}
 double e=.001,a=scene(x+e,y,z)-scene(x-e,y,z),b=scene(x,y+e,z)-scene(x,y-e,z),c=scene(x,y,z+e)-scene(x,y,z-e);
 double len=sqrt(a*a+b*b+c*c)+1e-10;a/=len;b/=len;c/=len;
 double ao=0;for(double k:{.05,.11,.26})ao+=max(0.,k-scene(x+k*a,y+k*b,z+k*c));
 double L=max(0.,-.42*a-.76*b+.49*c),S=pow(max(0.,-.28*a-.42*b+.86*c),18);
 double shade=(light?92+145*L+38*S:17+59*L+85*S)*(1-min(.8,ao*1.7))+34*pow(1-abs(c),3)+(rand()%9-4);
 putchar(clamp(int(shade),0,255));putchar(255);
 }
}
