package hello.data2_springtx.propagation;


import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.interceptor.DefaultTransactionAttribute;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import javax.sql.DataSource;

@Slf4j
@SpringBootTest
public class BasicTxTest {

    @Autowired
    PlatformTransactionManager txManager;

    @Test
    void commit() {
        log.info("트랜잭션 시작");
        TransactionStatus status = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션 커밋 시작");
        txManager.commit(status);
        log.info("트랜잭션 커밋 완료");
    }

    @Test
    void rollback() {
        log.info("트랜잭션 시작");
        TransactionStatus status = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션 롤백 시작");
        txManager.rollback(status);
        log.info("트랜잭션 롤백 완료");
    }

    @Test
    void double_commit() {
        log.info("트랜잭션1 시작");
        TransactionStatus tx1 = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션1 커밋 시작");
        txManager.commit(tx1);
        log.info("트랜잭션1 커밋 완료");

        log.info("트랜잭션2 시작");
        TransactionStatus tx2 = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션2 커밋 시작");
        txManager.commit(tx2);
        log.info("트랜잭션2 커밋 완료");
    }

    @Test
    void double_commit_and_rollback() {
        log.info("트랜잭션1 시작");
        TransactionStatus tx1 = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션1 커밋 시작");
        txManager.commit(tx1);
        log.info("트랜잭션1 커밋 완료");

        log.info("트랜잭션2 시작");
        TransactionStatus tx2 = txManager.getTransaction(new DefaultTransactionDefinition());

        log.info("트랜잭션2 롤백 시작");
        txManager.rollback(tx2);
        log.info("트랜잭션2 롤백 완료");
    }

    /**
     * 스프링의 트랜잭션 전파(Propagation)은 기본적으로 별도의 옵션 설정이 없는 한, 기존 트랜잭션의 커넥션을 그대로 이어 받아
     * 중첩 트랜잭션이 실행이 된다. (이걸, "내부 트랜잭션이 외부 트랜잭션에 참여한다"라고 표현한다)
     * -> 즉, 외부 트랜잭션과 내부 트랜잭션이 하나의 물리 트랜잭션으로 묶여 있다.
     *
     * Q. 근데 트랜잭션에서 하나의 커넥션에서는 딱 한 번만 커밋을 할 수가 있는데 아래에서는 2번 커밋을 하고 있다. 왜?
     * A.
     */

    @Test
    @DisplayName("트랜잭션 전파 예시1")
    void inner_commit() {
        log.info("외부 트랜잭션 시작");
        TransactionStatus outerStatus = txManager.getTransaction(new DefaultTransactionAttribute());
        // isNewTransaction() : 처음 수행된 트랜잭션인지 아닌지
        // 출력 결과 : isNewTransaction=true
        log.info("outer.isNewTransaction={}",outerStatus.isNewTransaction());

        // 중첩 트랜잭션 실행
        log.info("내부 트랜잭션 시작");
        TransactionStatus innerStatus = txManager.getTransaction(new DefaultTransactionAttribute());

        // 출력 결과 : isNewTransaction=false
        log.info("innserStatus.isNewTransaction={}",innerStatus.isNewTransaction());
        log.info("내부 트랜잭션 커밋");
        txManager.commit(innerStatus);

        log.info("외부 트랜잭션 커밋");
        txManager.commit(outerStatus);
    }

    @Test
    @DisplayName("트랜잭션 전파 예시2(외부 트랜잭션에서 롤백 발생)")
    void outer_rollback() {
        log.info("외부 트랜잭션 시작");
        TransactionStatus outerStatus = txManager.getTransaction(new DefaultTransactionAttribute());
        log.info("outer.isNewTransaction={}",outerStatus.isNewTransaction());

        // 중첩 트랜잭션 실행
        log.info("내부 트랜잭션 시작");
        TransactionStatus innerStatus = txManager.getTransaction(new DefaultTransactionAttribute());

        log.info("innserStatus.isNewTransaction={}",innerStatus.isNewTransaction());
        log.info("내부 트랜잭션 커밋");
        txManager.commit(innerStatus);

        log.info("외부 트랜잭션 커밋");
        txManager.rollback(outerStatus);
    }

    /**
     * Q. 외부 트랜잭션 롤백과 달리 왜 내부 트랜잭션 롤백 발생 시에는 UnexpectedRollbackException 예외를 던질까?
     * A. 내부 트랜잭션 롤백/외부 트랜잭션 커밋 상황에서는, 실제 외부 트랜잭션에서는 실제로 커밋을 호출했는데 그와 반대되는 롤백이 실행됐음으로,
     * 개발자가에 왜 커밋이 실패했는지에 대한 이유(내부 트랜잭션에서 롤백 발생)를 알려줘야 개발자가 왜 외부 트랜잭션에서 커밋 시 롤백이 됐는지를 명확히 알고, 대처를 할 수 있기 때문이다.
     * 즉, 기대돼지 않은 상황이 발생했음을 알려주기 위한 예외이다.
     * ※외부 트랜잭션 롤백 시에는 개발자가 롤백이 기대되는 상황에 롤백이 발생했으므로, UnexpectedRollbackException 예외를 던질 필요가 없다.
     */
    @Test
    @DisplayName("트랜잭션 전파 예시3(내부 트랜잭션에서 롤백 발생)")
    void innter_rollback() {
        log.info("외부 트랜잭션 시작");
        TransactionStatus outerStatus = txManager.getTransaction(new DefaultTransactionAttribute());
        log.info("outer.isNewTransaction={}",outerStatus.isNewTransaction());

        // 중첩 트랜잭션 실행
        log.info("내부 트랜잭션 시작");
        TransactionStatus innerStatus = txManager.getTransaction(new DefaultTransactionAttribute());

        log.info("innserStatus.isNewTransaction={}",innerStatus.isNewTransaction());
        log.info("내부 트랜잭션 롤백");
        // rollback(innerStatus) 실행 결과 로그 : Participating transaction failed - marking existing transaction as [rollback-only]
        // -> 이 과정에서 [rollback-only] 설정이 트랜잭션에 적용된다
        txManager.rollback(innerStatus);

        log.info("외부 트랜잭션 커밋");
        // commit(outerStatus) 실행 시 로그 : Global transaction is marked as rollback-only
        // -> 외부 트랜잭션에서 commit이 실행이 돼도 내부 트랜잭션에 의한 [rollback-only] 설정에 의해서 commit은 실행이 안 되고 오로지 롤백만 된다.
        // 그리고 commit을 하는 순간 UnexpectedRollbackException 예외가 발생된다.
        Assertions.assertThatThrownBy(()->txManager.commit(outerStatus))
                        .isInstanceOf(UnexpectedRollbackException.class);

    }

    @Test
    @DisplayName("트랜잭션 전파 예시4(내부/외부 트랜잭션을 별도의 트랜잭션 커넥션으로 실행)")
    void innter_rollback_requires_new() {
        log.info("외부 트랜잭션 시작");
        TransactionStatus outerStatus = txManager.getTransaction(new DefaultTransactionAttribute());

        // outerStatus.isNewTransaction() -> true
        log.info("outer.isNewTransaction={}",outerStatus.isNewTransaction());

        // 중첩 트랜잭션 실행 : 기존 트랜잭션과는 다른 트랜잭션 커넥션 획득
        log.info("내부 트랜잭션 시작");
        DefaultTransactionAttribute innerDefinition = new DefaultTransactionAttribute();
        // 디폴트값은 TransactionDefinition.PROPAGATION_REQUIRED이다.
        // -> 즉 다른 트랜잭션에 참여한다는 뜼
        innerDefinition.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        TransactionStatus innerStatus = txManager.getTransaction(innerDefinition);

        // innerStatus.isNewTransaction() -> true
        log.info("innserStatus.isNewTransaction={}",innerStatus.isNewTransaction());
        log.info("내부 트랜잭션 롤백");
        txManager.rollback(innerStatus);

        log.info("외부 트랜잭션 커밋");
        txManager.commit(outerStatus);
    }


    @TestConfiguration
    static class Config {
        @Bean
        public PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }
}
