import arisemod.ritual.ExtractionRules; import arisemod.ritual.ExtractionRules.Outcome; import arisemod.config.AriseConfig;
public class RulesTest { static int n; static void ok(boolean b){ n++; if(!b) throw new AssertionError("#"+n); }
 public static void main(String[] a){
  ok(ExtractionRules.resolve(0,0.49f)==Outcome.SUCCESS); ok(ExtractionRules.resolve(0,0.5f)==Outcome.RETRY);
  ok(ExtractionRules.resolve(1,0.9f)==Outcome.RETRY); ok(ExtractionRules.resolve(2,0.9f)==Outcome.EXHAUSTED);
  ok(ExtractionRules.resolve(2,0.1f)==Outcome.SUCCESS); ok(ExtractionRules.resolve(3,0.0f)==Outcome.EXHAUSTED);
  ok(ExtractionRules.hasCapacity(5)); ok(!ExtractionRules.hasCapacity(6));
  var r=new java.util.Random(1); int win=0, total=200000;
  for(int i=0;i<total;i++) for(int u=0;u<3;u++){ var o=ExtractionRules.resolve(u,r.nextFloat()); if(o==Outcome.SUCCESS){win++;break;} if(o==Outcome.EXHAUSTED)break; }
  ok(Math.abs(win/(double)total-0.875)<0.005);
  ok(AriseConfig.EMERGE_END<AriseConfig.HOLD_END && AriseConfig.DESCEND_END<AriseConfig.TRANSFORM_END && AriseConfig.MOVE_END<AriseConfig.AWAKENING_TICKS);
  System.out.println("lulus "+n+" assertion, peluang total="+win/(double)total); }}
