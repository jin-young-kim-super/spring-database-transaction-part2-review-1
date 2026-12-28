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
}