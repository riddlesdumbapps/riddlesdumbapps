package ca.riddlesdumbapps.dumbbricks;
import java.awt.*;import java.awt.image.*;import java.io.File;import java.util.*;
public class T implements Host{
 Graphics2D g;int u=2;HashMap<String,String> m=new HashMap<>();
 public void rect(int x,int y,int w,int h,int c){g.setColor(new Color(c));g.fillRect(x*u,y*u,w*u,h*u);}
 public void sound(int i){} public String load(String k,String d){return m.getOrDefault(k,d);} public void save(String k,String v){m.put(k,v);}
 public void exit(){}
 static java.util.List<BufferedImage> shots=new ArrayList<>();
 void shot(Game q){BufferedImage b=new BufferedImage(480,854,1);g=b.createGraphics();q.draw();shots.add(b);}
 static void ck(boolean b,String s){if(!b)throw new RuntimeException("FAIL "+s);System.out.println("ok "+s);}
 static long t=1000;static Random R=new Random(3);static float off;
 static void run(Game q,int ms){for(int i=0;i<ms;i+=16){t+=16;q.tick(t);}}
 static int hitsSeen;
 static void bot(Game q){Game.Ball b=null;for(Game.Ball x:q.balls)if(b==null||x.y>b.y&&x.vy>0)b=x;if(b==null)return;
  if(b.stuck){q.press(Game.OK,false);return;} if(hitsSeen!=q.hits){hitsSeen=q.hits;off=(R.nextFloat()-.5f)*q.paddleW()*.8f;}
  float x=b.x+3;if(b.vy>0){x+=b.vx/b.vy*(q.paddleY()-b.y);while(x<0||x>Game.FW)x=x<0?-x:2*Game.FW-x;}
  float e=x+off-q.px;if(e>4){q.release(Game.LEFT);q.press(Game.RIGHT,false);}else if(e<-4){q.release(Game.RIGHT);q.press(Game.LEFT,false);}else{q.release(Game.LEFT);q.release(Game.RIGHT);}}
 public static void main(String[] a)throws Exception{
  T h=new T();h.m.put("all","KAO\t690\nABC\t500\n");Game q=new Game(h,new Random(5),t);q.size(240,427);ck(q.state==Game.TITLE&&q.scores.top().size()==2,"opens on menu, old all-time scores kept");h.shot(q);
  q.press(Game.DIGIT+2,false);q.press(Game.DIGIT+5,false);ck(q.state==Game.ABOUT,"about");h.shot(q);q.press(Game.DIGIT,false);q.press(Game.DOWN,false);
  q.press(Game.OK,false);run(q,600);h.shot(q);
  q.press(Game.LEFT,false);q.suspend();ck(q.state==Game.PAUSE&&!q.holdL,"flip close pauses, no stuck key");h.shot(q);
  q.press(Game.DOWN,false);q.press(Game.OK,false);ck(!q.soundOn,"sound toggle");q.press(Game.UP,false);q.press(Game.OK,false);ck(q.state==Game.PLAY,"resume");
  run(q,1000);q.press(Game.OK,false);ck(!q.balls.get(0).stuck,"launch");run(q,100);q.press(Game.OK,false);ck(q.state==Game.PLAY,"double press doesn't pause");run(q,600);q.press(Game.OK,false);ck(q.state==Game.PAUSE,"OK pauses");q.press(Game.DIGIT,false);ck(q.state==Game.PLAY,"0 resumes");
  boolean s1=false;int lv=1;
  while(q.level<Game.LEVELS.length+2){bot(q);run(q,16);q.lives=3;int n=0;for(int b:q.brick)if(b>0)n++;if(n!=q.left||q.state!=Game.PLAY)throw new RuntimeException("count/state");
   for(Game.Ball b:q.balls)if(!b.stuck&&(b.x<0||b.x>Game.FW-6||b.y<0||Math.abs(b.vx*b.vx+b.vy*b.vy-1)>.01||Math.abs(b.vy)<.29))throw new RuntimeException("ball");
   if(!s1&&q.level==1&&q.balls.size()>1){h.shot(q);s1=true;}
   if(q.level!=lv){lv=q.level;if(lv==12||lv==19)h.shot(q);}}
  ck(true,"all layouts clearable, then loops");
  q.lives=1;q.release(Game.LEFT);q.release(Game.RIGHT);while(q.state==Game.PLAY){if(q.balls.get(0).stuck)q.press(Game.OK,false);q.wideMs=0;run(q,16);}
  int sc=q.score;run(q,2300);ck(q.state==Game.ENTRY,"initials for "+sc);run(q,16);for(int k:new int[]{5,5,2,6,6,6})q.press(Game.DIGIT+k,false);q.press(Game.OK,false);ck(q.state==Game.TABLE&&q.newRow==0,"table");
  for(int i=1;i<13;i++)q.scores.add("A"+(char)('A'+i)+"Z",i*730);run(q,250);h.shot(q);
  Game z=new Game(h,new Random(1),t);ck(z.scores.top().size()==10&&z.scores.top().get(0).score==sc,"scores persist over restart");
  BufferedImage o=new BufferedImage(4*490,2*864,1);Graphics2D gg=o.createGraphics();gg.setColor(Color.GRAY);gg.fillRect(0,0,9999,9999);
  for(int i=0;i<shots.size()&&i<8;i++)gg.drawImage(shots.get(i),i%4*490,i/4*864,null);javax.imageio.ImageIO.write(o,"png",new File("out/shots.png"));
 }
}
