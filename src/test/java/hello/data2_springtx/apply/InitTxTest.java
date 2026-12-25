package hello.data2_springtx.apply;


import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@SpringBootTest
public class InitTxTest {

    @Autowired
    Hello hello;

    @Test
    void init_by_postconstruct() {
        // hello.initV1,initV2을 직접 호출하지 않고, 초기화 시점에 호출하고 싶음.
        // -> 이때 @Transactional이 적용 안 되는 것을 확인할 수가 있다.
        // 그 이유는 @Transactional(트랜잭션 AOP : 트랜잭션 매니저 등)가 적용되기 전에 @PostContruct에 의해 먼저
        // initV1()가 호출되고 나서야 @Transactiona(트랜잭션 AOP)가 적용되기 때문이다.

        // initV2에서는 제대로 트랜잭션이 적용된 것을 확인할 수가 있다.
    }

    @TestConfiguration
    static class InitTxTestConfig {
        @Bean
        Hello hello() {
            return new Hello();
        }
    }

    static class Hello {

        /**
         * @PostConstruct
         * -> Hello가 빈 등록 후 초기화 시점에 initV1 메서드가 자동 호출된다.
         */
        @PostConstruct
        @Transactional
        public void initV1() {
            boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
            log.info("Hello.initV1 : isTxActive={}",txActive);
        }

        /**
         * @EventListenr(ApplicationReadyEvent.class)를 이용해서 Hello 빈이 아니라 스프링 AOP를 비롯한 모~~든 빈들이 스프링 컨테이너에
         * 다 등록이 되고 나서 코드를 자동 실행하게 하면 된다.
         */
        @EventListener(ApplicationReadyEvent.class)
        @Transactional
        public void initV2() {
            boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
            log.info("Hello.initV2 : isTxActive={}",txActive);
        }
    }
}
