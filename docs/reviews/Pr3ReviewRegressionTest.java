package investment.trading;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class Pr3ReviewRegressionTest {
 @Test void repeatedPurchasesPreserveExactCost() {
  long[] price={1};
  TradeService s=new TradeService(code->price[0]);
  Account a=new Account(100);
  assertTrue(s.execute(a,new Order(OrderType.BUY,"AAA",2)).isFilled());
  price[0]=2;
  assertTrue(s.execute(a,new Order(OrderType.BUY,"AAA",1)).isFilled());
  assertTrue(s.execute(a,new Order(OrderType.BUY,"AAA",1)).isFilled());
  assertEquals(2,a.snapshot(code->2).holdings().get(0).profit());
 }
 @Test void partialSalePreservesRemainingCostRemainder() {
  long[] price={3}; TradeService s=new TradeService(code->price[0]);
  Account a=new Account(100);
  s.execute(a,new Order(OrderType.BUY,"AAA",2));
  price[0]=4; s.execute(a,new Order(OrderType.BUY,"AAA",1));
  s.execute(a,new Order(OrderType.SELL,"AAA",1));
  assertEquals(1,a.snapshot(code->4).holdings().get(0).profit());
 }
 @Test void maxQuantityHandlesPositiveLongBudgetWithoutOverflow() {
  TradeService s=new TradeService(code->1);
  long q=assertDoesNotThrow(()->s.maxBuyQuantity(Long.MAX_VALUE,1));
  java.math.BigInteger budget=java.math.BigInteger.valueOf(Long.MAX_VALUE);
  java.math.BigInteger gross=java.math.BigInteger.valueOf(q);
  assertTrue(gross.add(gross.add(java.math.BigInteger.valueOf(999)).divide(java.math.BigInteger.valueOf(1000))).compareTo(budget)<=0);
 }
 @Test void sellDoesNotRequireBuyCostToFitLong() {
  long[] price={1}; TradeService s=new TradeService(code->price[0]);
  Account a=new Account(2);
  assertTrue(s.execute(a,new Order(OrderType.BUY,"AAA",1)).isFilled());
  price[0]=Long.MAX_VALUE-1;
  assertTrue(s.execute(a,new Order(OrderType.SELL,"AAA",1)).isFilled());
 }
 @Test void cashOverflowRejectionPreservesWholeAccount() {
  long[] price={1}; TradeService s=new TradeService(code->price[0]);
  Account a=new Account(Long.MAX_VALUE);
  assertTrue(s.execute(a,new Order(OrderType.BUY,"AAA",1)).isFilled());
  long cash=a.getCash(); var history=a.getTransactions();
  price[0]=4;
  assertEquals(TradeStatus.AMOUNT_TOO_LARGE,s.execute(a,new Order(OrderType.SELL,"AAA",1)).status());
  assertEquals(cash,a.getCash()); assertEquals(1,a.quantityOf("AAA")); assertEquals(history,a.getTransactions());
 }
 @Test void populatedSnapshotIsIndependentAndImmutable() {
  TradeService s=new TradeService(code->1000); Account a=new Account(10000);
  s.execute(a,new Order(OrderType.BUY,"AAA",2));
  var before=a.snapshot(code->1000);
  s.execute(a,new Order(OrderType.SELL,"AAA",1));
  assertEquals(2,before.holdings().get(0).quantity());
  assertThrows(UnsupportedOperationException.class,()->before.holdings().clear());
 }
}
