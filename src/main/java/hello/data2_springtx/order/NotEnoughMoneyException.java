package hello.data2_springtx.order;

/**
 * 결제 잔고 부족 시 발행하는 비지니스 예외
 */
public class NotEnoughMoneyException extends Exception{
    public NotEnoughMoneyException(String message) {
        super(message);
    }
}
