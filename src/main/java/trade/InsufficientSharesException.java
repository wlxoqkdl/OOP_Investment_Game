package trade;

/** 보유 주식 수량이 부족할 때 발생. */
public class InsufficientSharesException extends RuntimeException {
    public InsufficientSharesException(String message) {
        super(message);
    }
}
