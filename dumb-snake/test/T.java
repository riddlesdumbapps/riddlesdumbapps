package ca.riddlesdumbapps.dumbsnake;
import java.awt.*;import java.awt.image.*;import java.io.File;import java.util.*;
public class T implements Host{
 Graphics2D g;int u=2;HashMap<String,String> m=new HashMap<>();boolean exited;
 public void rect(int x,int y,int w,int h,int c){g.setColor(new Color(c));g.fillRect(x*u,y*u,w*u,h*u);}
 public void sound(int i){} public String load(String k,String d){return m.getOrDefault(k,d);} public void save(String k,String v){m.put(k,v);}
 public void exit(){exited=true;}
 static java.util.List<BufferedImage> shots=new ArrayList<>();
 void shot(Game q,int w,int h){BufferedImage b=new BufferedImage(w*u,h*u,1);g=b.createGraphics();q.draw();shots.add(b);}
 static void ck(boolean b,String s){if(!b)throw new RuntimeException("FAIL "+s);System.out.println("ok "+s);}
 static long t=1000;
 static void run(Game q,int ms){for(int i=0;i<ms;i+=16){t+=16;q.tick(t);}}
 // BFS bot, falls back to any safe move
 static void bot(Game q){int goal=q.bonus>=0?q.bonus:q.apple;int n=q.cols*q.rows;int[] first=new int[n];Arrays.fill(first,-1);ArrayDeque<Integer> Q=new ArrayDeque<>();int h=q.cell(0);
  int[] dx={0,1,0,-1},dy={-1,0,1,0};int pick=-1;
  for(int d=0;d<4;d++){int x=h%q.cols+dx[d],y=h/q.cols+dy[d];if(d==(q.dir+2)%4||x<0||y<0||x>=q.cols||y>=q.rows)continue;int c=y*q.cols+x;if(q.used[c])continue;pick=d;first[c]=d;Q.add(c);}
  while(!Q.isEmpty()){int c=Q.poll();if(c==goal){pick=first[c];break;}for(int d=0;d<4;d++){int x=c%q.cols+dx[d],y=c/q.cols+dy[d];if(x<0||y<0||x>=q.cols||y>=q.rows)continue;int e=y*q.cols+x;if(q.used[e]||first[e]>=0)continue;first[e]=first[c];Q.add(e);}}
  if(pick>=0&&pick!=q.dir)q.press(pick,false);}
 public static void main(String[] a)throws Exception{
  T h=new T();Game q=new Game(h,new Random(5),t);q.size(240,427);
  ck(q.state==Game.TITLE,"opens on menu");q.press(Game.DIGIT+2,false);q.press(Game.DIGIT+5,false);ck(q.state==Game.ABOUT,"about");h.shot(q,240,427);q.press(Game.DIGIT,false);q.press(Game.DOWN,false);ck(q.state==Game.TITLE&&q.menu==0,"0 = back");h.m.put("all","OLD\t30\n");
  // basics
  q.press(Game.OK,false);ck(q.state==Game.PLAY,"starts");run(q,300);h.shot(q,240,427);run(q,910);q.press(Game.LEFT,false);ck(q.turns.isEmpty(),"no 180 reversal");
  q.press(Game.UP,false);q.press(Game.LEFT,false);ck(q.turns.size()==2,"fast double turn queued");run(q,400);ck(q.dir==Game.LEFT&&q.state==Game.PLAY,"u-turn ok");
  q.suspend();ck(q.state==Game.PAUSE,"flip close pauses");int c=q.cell(0);run(q,3000);ck(c==q.cell(0),"pause freezes");h.shot(q,240,427);
  q.press(Game.DOWN,false);boolean so=q.soundOn;q.press(Game.OK,false);ck(so!=q.soundOn,"sound in pause menu");q.press(Game.UP,false);q.press(Game.OK,false);ck(q.state==Game.PLAY,"resume");run(q,30000);ck(q.state==Game.TABLE,"0 pts: no initials, table");
  // bot games
  boolean s=false;int maxs=0;
  for(int gm=0;gm<14;gm++){q.press(Game.OK,false);int last=-1;while(q.state==Game.PLAY){if(q.cell(0)!=last&&q.turns.isEmpty()){last=q.cell(0);if(q.eaten<2+gm*3||gm==13)bot(q);}run(q,16);
    int u=0;for(boolean b:q.used)if(b)u++;if(u!=q.len)throw new RuntimeException("body mismatch");
    if(!s&&q.eaten>=20&&q.bonus>=0){h.shot(q,240,427);s=true;}}
   if(gm==0)h.shot(q,240,427);
   maxs=Math.max(maxs,q.score);int sc=q.score;boolean ql=q.scores.qualifies(sc);run(q,1700);
   if(ql){ck(q.state==Game.ENTRY,"initials prompt "+sc);run(q,400);
    if(gm==0){h.save("x","");Game r=new Game(h,new Random(1),t);ck(r.state==Game.ENTRY&&r.score==sc,"score survives app kill");
     for(int k:new int[]{5,5,2,6,6,6})q.press(Game.DIGIT+k,false);ck(new String(q.name).equals("KAO"),"multitap "+new String(q.name));h.shot(q,240,427);}
    else {q.press(Game.UP,false);q.press(Game.UP,true);}
    for(int z=0;z<3&&q.state==Game.ENTRY;z++)q.press(Game.OK,false);}
   ck(q.state==Game.TABLE,"table");if(gm==11)h.shot(q,240,427);}
  var d=q.scores.top();ck(d.size()==10,"10 rows");for(int i=1;i<10;i++)if(d.get(i-1).score<d.get(i).score)ck(false,"sorted");
  System.out.println("max bot score "+maxs);
  q.press(Game.DIGIT,false);h.shot(q,240,427);
  Game z=new Game(h,new Random(2),t+86400000L*400);ck(z.scores.top().size()==10&&z.scores.top().get(0).score==maxs,"scores persist over restart and a year later");
  q.press(Game.BACK,false);ck(h.exited,"back exits");
  int W=0;for(var b:shots)W+=b.getWidth()/2+8;BufferedImage o=new BufferedImage(shots.size()/2*0+4*490,2*864,1);Graphics2D gg=o.createGraphics();gg.setColor(Color.GRAY);gg.fillRect(0,0,9999,9999);
  for(int i=0;i<shots.size()&&i<8;i++)gg.drawImage(shots.get(i),i%4*490,i/4*864,null);javax.imageio.ImageIO.write(o,"png",new File("out/shots.png"));System.out.println(shots.size()+" shots");
 }}
