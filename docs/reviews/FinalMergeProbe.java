import investment.trading.*;
import java.math.BigInteger;
import java.util.*;
public class FinalMergeProbe {
 static void check(boolean ok,String detail) { if(!ok) throw new AssertionError(detail); }
 public static void main(String[] args) {
  int count=0;
  for(int bp:new int[]{0,10,20,500,10000}) {
   var random=new Random(20261201L+bp);
   var prices=new HashMap<String,Long>();
   for(String s:List.of("AAA","BBB","CCC")) prices.put(s,1000L);
   PriceSource source=new PriceSource(){
    public long priceOf(String code){return prices.getOrDefault(code,0L);}
    public boolean containsSymbol(String code){return prices.containsKey(code);}
   };
   var service=new TradeService(source,new FeePolicy(bp));
   var account=new Account(1000000);
   long cash=1000000; int filled=0;
   var quantities=new HashMap<String,Long>(); var costs=new HashMap<String,Long>();
   for(int i=0;i<2000;i++) {
    String code=new String[]{"AAA","BBB","CCC","UNKNOWN"}[random.nextInt(4)];
    for(String s:prices.keySet()) prices.put(s,1L+random.nextInt(10000));
    boolean buy=random.nextBoolean(); long q=1+random.nextInt(200);
    long price=prices.getOrDefault(code,0L); long gross=price*q;
    long fee=BigInteger.valueOf(gross).multiply(BigInteger.valueOf(bp)).add(BigInteger.valueOf(9999)).divide(BigInteger.valueOf(10000)).longValueExact();
    long held=quantities.getOrDefault(code,0L),cost=costs.getOrDefault(code,0L);
    TradeStatus expected=!prices.containsKey(code)?TradeStatus.UNKNOWN_SYMBOL
      :buy&&gross+fee>cash?TradeStatus.INSUFFICIENT_FUNDS
      :!buy&&q>held?TradeStatus.INSUFFICIENT_SHARES:TradeStatus.FILLED;
    var oldHistory=account.getTransactions();
    var result=service.execute(account,new Order(buy?OrderType.BUY:OrderType.SELL,code,q));
    check(result.status()==expected,"status rate="+bp+" step="+i);
    if(expected==TradeStatus.FILLED) {
     filled++;
     if(buy){cash-=gross+fee; quantities.put(code,held+q);costs.put(code,cost+gross);}
     else { cash+=gross-fee; quantities.put(code,held-q);costs.put(code,cost-BigInteger.valueOf(cost).multiply(BigInteger.valueOf(q)).divide(BigInteger.valueOf(held)).longValueExact()); }
    } else check(oldHistory.equals(account.getTransactions()),"rejected history changed");
    check(account.getCash()==cash,"cash");
    var state=account.snapshot(source);long value=0;
    for(var h:state.holdings()){
     check(h.quantity()==quantities.get(h.code()),"quantity");
     check(h.totalCost()==costs.get(h.code()),"totalCost");
     long v=h.quantity()*prices.get(h.code());value+=v;
     check(h.profit()==v-costs.get(h.code()),"profit");
    }
    for(String s:prices.keySet())check(account.quantityOf(s)==quantities.getOrDefault(s,0L),"missing holding");
    check(state.totalAssets()==cash+value,"totalAssets");
    check(account.getTransactions().size()==filled,"history count");count++;
   }
  }
  System.out.println("PASS: "+count+" seeded trades across five fee rates; cash, quantities, cost, profit, total assets and failure-state preservation match independent model.");
 }
}
