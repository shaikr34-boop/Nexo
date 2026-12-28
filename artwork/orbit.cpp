#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <algorithm>
using namespace std;
const int W=2160,H=960;
struct Hit{float z=-1e6f,x,y,n;};
Hit pixels[H][W];
void bead(double X,double Y,double Z,double r){
 for(int j=max(0,int(Y-r));j<min(H,int(Y+r+1));++j)
 for(int i=max(0,int(X-r));i<min(W,int(X+r+1));++i){
 double a=(i-X)/r,b=(j-Y)/r,t=1-a*a-b*b;
 if(t<0)continue;
 double d=sqrt(t),z=Z+r*d;
 if(z>pixels[j][i].z)pixels[j][i]={float(z),float(a),float(b),float(d)};
 }
}
int main(int argc,char**argv){
 bool white=argc>1;
 for(int i=0;i<6000;i++){
   double t=i*2*M_PI/6000,x=692*cos(t),y=239*sin(2*t)-.122*x,z=240*sin(t);
   bead(1080+x,480+y,z,134+38*sin(3*t+.4));
 }
 bead(179,262,79,67);bead(2010,729,0,83);bead(1903,88,12,28);bead(288,851,0,34);
 for(int y=0;y<H;y++)for(int x=0;x<W;x++){
  Hit p=pixels[y][x];if(p.z< -1e5f){putchar(0);putchar(0);continue;}
  double l=max(0.,-.44*p.x-.79*p.y+.425*p.n),s=max(0.,-.3*p.x-.51*p.y+.805*p.n);
  double ao=0;
  for(int k=0;k<12;k++)for(int d:{24,70,140}){
    int u=x+d*cos(k*M_PI/6),v=y+d*sin(k*M_PI/6);
    if(u>=0&&v>=0&&u<W&&v<H&&pixels[v][u].z>p.z+d*.95)ao+=1./36;
  }
  double val=white?87+155*l+31*pow(s,20):14+47*l+64*pow(s,30);
  val=val*(1-.74*ao)+pow(1-p.n,3)*44+((rand()%100)/100.-.5)*10;
  putchar(clamp(int(val),0,255));putchar(255);
 }
}
