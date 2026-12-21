package hello.data2_springtx.apply;


import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 스프링 트랜잭션이 적용됐는지 확인
 */

@Slf4j
@SpringBootTest
public class TxBasicTest {

    @Autowired
    BasicService basicService;


    @Test
    void proxyCheck() {
        log.info("AOP Proxy class={}",basicService.getClass());
        assertThat(AopUtils.isAopProxy(basicService)).isTrue();
    }

    @Test
    void txTest() {
        basicService.tx();
        basicService.nonTx();
    }


    @TestConfiguration
    static class TxApplyBasicConfig {

        @Bean
        BasicService basicService() {
            return new BasicService();
        }
    }

    @Slf4j
    static class BasicService {

        /**
         * 클래스 위만 아니라, 메서드 중 하나라도 @Transactional이 있으면 해당 클래스는 프록시로 만들어 진다.
         */
        @Transactional
        public void tx() {
            log.info("call tx");
            // 트랜잭션 동기화 매니저(TransactionSynchronizationManager)는 ThreadLocal에 트랜잭션 커넥션을 보관한다고 했다.
            // 고로, tx()를 실행시키는 Thread를 보고 트랜잭션 동기화 매니저가 해당 Thread가 트랜잭션 실행 중인지 ThreadLocal을 뒤지고
            // 만약 트랜잭션 실행 중인 Thread라면 아래의 코드에서 트랜잭션 활성화 여부를 반환!
            boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
            log.info("tx actice={}",txActive);
        }

        public void nonTx() {
            log.info("call nonTx");
            boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
            log.info("tx actice={}",txActive);
        }
    }

}
