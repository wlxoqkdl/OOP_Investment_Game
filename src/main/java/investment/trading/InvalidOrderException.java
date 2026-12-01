package investment.trading;

/** 주문 형식이 잘못되었을 때 발생한다 (종류 없음, 빈 종목 코드, 수량 0 이하). */
public class InvalidOrderException extends RuntimeException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
