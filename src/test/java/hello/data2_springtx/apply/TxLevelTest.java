package hello.data2_springtx.apply;


import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;


/**
 * @Transactional(readOnly=true)
 * -> 트랜잭션 실행 시, 오로지 읽기 작업만 가능(쓰기/변경/삭제 불가). 자세한 건 뒤에서 다룰 예정
 * ※디폴트는 readOnly=false이다
 */

@Slf4j
@SpringBootTest
public class TxLevelTest {

    @Autowired
    LevelService levelService;


    @Test
    void orderTest() {
        levelService.read();
        levelService.write();
    }

    @TestConfiguration
    static class TxLevelConfig {

        @Bean
        LevelService levelService() {
            return new LevelService();
        }
    }


    @Slf4j
    @Transactional(readOnly = true)
    static class LevelService {

        @Transactional(readOnly = false)
        public void write() {
            log.info("call write");
            printTxInfo();
        }

        //@Transactional(readOnly = true)가 자동 적용
        public void read() {
            log.info("call read");
            printTxInfo();
        }

        public void printTxInfo() {
            boolean txActive = TransactionSynchronizationManager.isActualTransactionActive();
            log.info("tx active={}",txActive);

            boolean readOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();
            log.info("tx readOnly={}",readOnly);
        }
    }
}
