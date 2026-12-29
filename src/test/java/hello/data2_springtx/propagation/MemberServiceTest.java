package hello.data2_springtx.propagation;

import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.UnexpectedRollbackException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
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

    /**
     * MemberService @Transactional:ON
     * MemberRepository @Transactional:ON
     * LogRepository @Transactional:ON Exception
     * 주의!! 이 케이스는 BasicTxTest의 innter_rollback 테스트와는 달리 UnexpectedRollbackException가 발생하지 않는다.
     * -> 왜냐하면 UnexpectedRollbackException는 외부 트랜잭션 커밋 시에, 혹시 내부 트랜잭션에서 롤백이 발생했는 지를 확인하고(rollback-only 설정), 개발자에게 왜 커밋을 했는데
     * 롤백이 실행됐는지를 명시적으로 알려주기 위해 UnexpectedRollbackException를 던지는 것이다.
     * 그러나 지금 이 상황은 내부 트랜잭션에서 롤백이 일어나고, 외부 트랜잭션에서도 롤백이 일어 난 상황이다(내부 트랜잭션에서 외부 트랜잭션에 RuntimeException을 던졌기 때문)
     * 그래서 외부 트랜잭션에서는 절대 commit을 실행하지 않고 무조건 rollback을 실행하기 때문에, 개발자에게 UnexpectedRollbackException을 던져서 왜 커밋을 실행했는데 롤백이 결과적으로 실행됬는지
     * 알려줄 필요가 없다.
     */
    @Test
    void outerTxOn_fail() {
        //given
        String username = "로그 예외_outerTxOn_fail";
        //when
        Assertions.assertThatThrownBy(() -> memberService.joinV1(username))
                .isInstanceOf(RuntimeException.class);

        //then: 모든 데이터가 롤백된다.
        assertTrue(memberRepository.find(username).isEmpty());
        assertTrue(logRepository.find(username).isEmpty());
    }

    /**
     * MemberService @Transactional:ON
     * MemberRepository @Transactional:ON
     * LogRepository @Transactional:ON Exception
     * 주의! LogRepository에서 예외가 터지면 rollback-only 설정이 생긴다.
     * 그리고 현재 MemberService.joinV2에서 try-catch로 LogRepository에서 넘어온 RuntimeException 예외가 외부 트랜잭션으로 넘어 와도
     * 정상 흐름으로 잡아 버리고 있어서, 많은 개발자들이 commit을 기대하지만, MemberService에서는 결과적으로 rollback이 실행된다.
     * -> 외부 트랜잭션 commit 시, 트랜잭션 매니저에 rollback-only 설정이 있는지 확인하는데, 이떄 rollback-only 설정이 돼 있으므로,
     * commit 실행 시 UnexpectedRollbackException 예외가 발생하며, 롤백이 실행된다.
     * Q. 그럼 "회원 가입을 시도한 로그를 남기는데 실패하더라도 회원 가입은 유지되어야 한다."라는 요구사항을 어떻게 만족시킬까
     * A. 다음 시간에 학습(Hint : REQUIRED_NEW)
     */
    @Test
    void recoverException_fail() {
        //given
        String username = "로그 예외_recoverException_fail";
        //when
        Assertions.assertThatThrownBy(() -> memberService.joinV2(username))
                .isInstanceOf(UnexpectedRollbackException.class);

        //then: 모든 데이터가 롤백된다.
        assertTrue(memberRepository.find(username).isEmpty());
        assertTrue(logRepository.find(username).isEmpty());
    }

    /**
     * 요구사항 : "회원 가입을 시도한 로그를 남기는데 실패하더라도 회원 가입은 유지되어야 한다."라는 요구사항
     * MemberService @Transactional:ON
     * MemberRepository @Transactional:ON
     * LogRepository @Transactional(REQUIRES_NEW) Exception
     */
    @Test
    void recoverException_success() {
        //given
        String username = "로그 예외_recoverException_success";
        //when
        memberService.joinV2(username);
        //then: member 저장, log 롤백
        assertTrue(memberRepository.find(username).isPresent()); // 회원 가입 성공
        assertTrue(logRepository.find(username).isEmpty()); // 로그 이력 실패
    }
}