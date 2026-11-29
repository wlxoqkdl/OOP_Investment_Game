package trade;

/** 주문 자체가 잘못되었을 때 발생 (수량 0 이하, 빈 종목 코드, 잘못된 가격 등). */
public class InvalidOrderException extends RuntimeException {
    public InvalidOrderException(String message) {
        super(message);
    }
}
