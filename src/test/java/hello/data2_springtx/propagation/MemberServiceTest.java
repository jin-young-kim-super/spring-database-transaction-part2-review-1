package hello.data2_springtx.propagation;

import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;


@Slf4j
@SpringBootTest
class MemberServiceTest {

    @Autowired
    MemberService memberService;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    LogRepository logRepository;

    /**
     * 외부 트랜잭션이라는 것이 없는 상황
     * -> MemberRepository와 LogRepository에서 각각 별도의 트랜잭션 커넥션을 획득하여 트랜잭션 실행
     * memberService    @Transaction:OFF
     * memberREpository @Transaction : ON
     * logRepository    @Transaction : ON
     */
    @Test
    void outer_transaction_off() {
        //given
        String username = "outerTxOff_success";

        //when
        memberService.joinV1(username);

        //then
        assertTrue(memberRepository.find(username).isPresent());
        assertTrue(logRepository.find(username).isPresent());
    }

    /**
     * memberService    @Transaction:OFF
     * memberREpository @Transaction : ON
     * logRepository    @Transaction : ON(Exception 발생하여, 롤백)
     */
    @Test
    void outer_transaction_off_fail() {
        //given
        String username = "로그 예외_outer_transaction_off_fail";

        //when
        Assertions.assertThatThrownBy(() -> memberService.joinV1(username))
                .isInstanceOf(RuntimeException.class);

        //then
        assertTrue(memberRepository.find(username).isPresent());
        assertTrue(logRepository.find(username).isEmpty());
    }


    /**
     * 회원 가입과 로그 저장, 이 2개의 성공을 동시에 보장하려면 아래와 같이 트랜잭션을 하나로 묶으면 안된다
     * memberService    @Transaction:ON
     * memberREpository @Transaction : OFF
     * logRepository    @Transaction : OFF
     */
    @Test
    void singleTx() {
        //given
        String username = "outerTxOff_success";

        //when
        memberService.joinV1(username);

        //then
        assertTrue(memberRepository.find(username).isPresent());
        assertTrue(logRepository.find(username).isPresent());
    }

    /**
     * MemberService @Transactional:ON
     * MemberRepository @Transactional:ON
     * LogRepository @Transactional:ON
     */
    @Test
    void outerTxOn_success() {
        //given
        String username = "outerTxOn_success";
        //when
        memberService.joinV1(username);
        //then: 모든 데이터가 정상 저장된다.
        assertTrue(memberRepository.find(username).isPresent());
        assertTrue(logRepository.find(username).isPresent());
    }
}