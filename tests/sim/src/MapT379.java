package epp;
/** 1.2.2 (approvals 379 and 381): a rest area and the way into a tunnel, only passed by: the turn after them is the turn ahead (epp/KorTbt.rows, row, moved). Made-up names */
public class MapT379 extends MapT175{
 static final Object[] REST={3,"가나휴게소","가나휴게소(상행)"},TUNNEL={3,"터널 진입",""},FORK={14,"26km","나라"},LAST={3,"300m","다라"},IN={14,"가나휴게소","가나휴게소"},NAMED={3,"직진","가나터널 진입"};
 /** the list from turn no on, {row, metres from the one before} in turn, and the phone's distance: the turn told and its distance, then the next one and its way */
 static String go(int no,int m,Object... l)throws Exception{Thread.sleep(300);KorTbt.rows(no);for(int i=0;i<l.length;i+=2){Object[] r=(Object[])l[i];if(!KorTbt.row(no+i/2,(Integer)r[0],0,0,(Integer)l[i+1],(String)r[1],(String)r[2]))break;}
  int t=KorTbt.moved(m);if(t<0){t=no;KorTbt.movedM=m;}int n=KorTbt.rowAt(t,1);return t+" "+KorTbt.movedM+" next "+n+(n<0?"":" "+KorTbt.rowDist(1,-1));}
 static void t(String w,String want,String got){ck(w,got.equals(want),got);}
 public static void main(String[] z)throws Exception{Thread.sleep(3000);KorTbt.rowsOff();
  t("an ordinary turn stays as it is","4 900 next 5 300",go(4,900,FORK,5000,LAST,300));
  t("a new number with the old distance: as it is","5 900 next -1",go(5,900,LAST,300));
  KorTbt.rowsOff();go(6,40,FORK,5000,REST,18000,FORK,26000,LAST,300);
  t("a rest area after the turn ahead is not in the list","6 20 next 8 44000",go(6,20,FORK,5000,REST,18000,FORK,26000,LAST,300));
  t("the rest area is ahead, the distance still the turn's before","8 20 next 9 300",go(7,20,REST,18000,FORK,26000,LAST,300));
  t("once more","8 20 next 9 300",go(7,20,REST,18000,FORK,26000,LAST,300));
  t("its own distance: both ways together","8 44000 next 9 300",go(7,18000,REST,18000,FORK,26000,LAST,300));
  t("close by","8 26030 next 9 300",go(7,30,REST,18000,FORK,26000,LAST,300));
  t("the list again with new numbers: the distance goes on","11 26030 next 12 300",go(10,30,REST,18000,FORK,26000,LAST,300));
  t("and on","11 26010 next 12 300",go(10,10,REST,18000,FORK,26000,LAST,300));
  t("passed, the distance not yet: it stays","11 26010 next 12 300",go(11,10,FORK,26000,LAST,300));
  t("passed","11 25900 next 12 300",go(11,25900,FORK,26000,LAST,300));
  t("two rest areas and a tunnel in a row","23 31400 next 24 300",go(20,400,REST,9000,REST,10000,TUNNEL,20000,FORK,1000,LAST,300));
  t("nothing known after it: as it is","30 700 next 31 -1",go(30,700,REST,9000));
  t("the way into a rest area: as it is","31 800 next 32 300",go(31,800,IN,9000,LAST,300));
  t("a road's name with the words: as it is","32 650 next 33 300",go(32,650,NAMED,9000,LAST,300));
  go(33,50,REST,500,FORK,2000,LAST,300);
  t("the next turn's distance before its number: nothing leaps","34 2050 next 35 300",go(33,1990,REST,500,FORK,2000,LAST,300));
  t("its number","34 1980 next 35 300",go(34,1980,FORK,2000,LAST,300));
  KorTbt.rowsOff();t("another app's list: by the numbers","41",""+KorTbt.rowAt(40,1));
  System.out.println(bad==0?"MapT379 ok":"MapT379: "+bad+" WRONG");System.exit(bad==0?0:1);}}
