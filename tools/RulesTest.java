import arisemod.ritual.ExtractionRules; import arisemod.shadow.Formation; import arisemod.shadow.GuardRules; import arisemod.data.DataRules; import arisemod.ritual.ExtractionRules.Outcome; import arisemod.config.AriseConfig;
public class RulesTest { static int n; static void ok(boolean b){ n++; if(!b) throw new AssertionError("#"+n); }
 public static void main(String[] a){
  ok(ExtractionRules.resolve(0,0.49f,0.5f)==Outcome.SUCCESS); ok(ExtractionRules.resolve(0,0.5f,0.5f)==Outcome.RETRY);
  ok(ExtractionRules.resolve(1,0.9f,0.5f)==Outcome.RETRY); ok(ExtractionRules.resolve(2,0.9f,0.5f)==Outcome.EXHAUSTED);
  ok(ExtractionRules.resolve(2,0.1f,0.5f)==Outcome.SUCCESS); ok(ExtractionRules.resolve(3,0.0f,0.5f)==Outcome.EXHAUSTED);
  ok(ExtractionRules.hasCapacity(14)); ok(!ExtractionRules.hasCapacity(15));
  ok(ExtractionRules.chanceAt(0)==0.5f); ok(ExtractionRules.chanceAt(100)==0.5f);
  ok(Math.abs(ExtractionRules.chanceAt(2400)-0.10f)<1e-5); ok(Math.abs(ExtractionRules.chanceAt(6000)-0.10f)<1e-5);
  float prev=1; for(int t=0;t<=3000;t+=20){ float c=ExtractionRules.chanceAt(t); ok(c<=prev); prev=c; }
  var r=new java.util.Random(1); int win=0, total=200000;
  for(int i=0;i<total;i++) for(int u=0;u<3;u++){ var o=ExtractionRules.resolve(u,r.nextFloat(),0.5f); if(o==Outcome.SUCCESS){win++;break;} if(o==Outcome.EXHAUSTED)break; }
  ok(Math.abs(win/(double)total-0.875)<0.005);
  ok(AriseConfig.EMERGE_END<AriseConfig.HOLD_END && AriseConfig.DESCEND_END<AriseConfig.TRANSFORM_END && AriseConfig.MOVE_END<AriseConfig.AWAKENING_TICKS);
  for(int count=1;count<=15;count++){ var seen=new java.util.ArrayList<double[]>();
   for(int i=0;i<count;i++){ double[] o=Formation.preferred(i,count,137.0); double rad=Math.hypot(o[0],o[1]);
    ok(rad>=2.0-1e-9 && rad<=4.0+1e-9); for(double[] q:seen) ok(Math.hypot(o[0]-q[0],o[1]-q[1])>1.0); seen.add(o); } }
  // Validasi data
  ok(DataRules.maxHealth(Float.NaN)==20f); ok(DataRules.maxHealth(-1)==20f); ok(DataRules.maxHealth(1e9f)==1024f);
  ok(DataRules.health(Float.POSITIVE_INFINITY,20)==20f); ok(DataRules.health(-5,20)==0f); ok(DataRules.health(30,20)==20f);
  ok(DataRules.attempts(-1)==0); ok(DataRules.attempts(9)==3); ok(!DataRules.finite(0,Double.NaN,0));
  var map=new java.util.LinkedHashMap<Integer,Integer>(); for(int i=0;i<300;i++) map.put(i,i); DataRules.trim(map,256);
  ok(map.size()==256 && !map.containsKey(43) && map.containsKey(44));
  // Wilayah Guard
  ok(!GuardRules.returning(false,10.0)); ok(GuardRules.returning(false,10.1)); ok(GuardRules.returning(true,3.5));
  ok(!GuardRules.returning(true,3.0)); ok(GuardRules.shouldTeleport(14.5,0)); ok(GuardRules.shouldTeleport(11,5)); ok(!GuardRules.shouldTeleport(11,4));
  System.out.println("lulus "+n+" assertion, peluang total="+win/(double)total); }}
