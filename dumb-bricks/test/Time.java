package ca.riddlesdumbapps.dumbbricks;
import java.util.*;
public class Time{ public static void main(String[] a){ for(int L=1;L<=Game.LEVELS.length;L++){ long[] r=new long[60];int bricks=0,w=0;float sp=0;
 for(int k=0;k<60;k++){T h=new T();T.t=1000;T.R=new Random(k);Game q=new Game(h,new Random(k*7+1),1000);q.size(240,427);q.press(Game.OK,false);q.level=L-1;q.nextLevel();bricks=q.left;w=q.paddleW();sp=q.speed();long s=T.t;
  while(q.level==L){if(q.state!=Game.PLAY)throw new RuntimeException("state "+q.state);q.lives=3;T.bot(q);T.run(q,16);if(T.t-s>1200000)throw new RuntimeException("stuck "+L);}r[k]=(T.t-s)/1000;}
 Arrays.sort(r);System.out.println("L"+L+" bricks "+bricks+" paddle "+w+" speed "+sp+"  median "+r[30]+"s  p90 "+r[54]+"s max "+r[59]);}}}
