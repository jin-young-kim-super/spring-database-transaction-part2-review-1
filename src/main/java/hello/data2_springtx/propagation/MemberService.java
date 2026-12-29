package hello.data2_springtx.propagation;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final LogRepository logRepository;

    /**
     * 트랜잭션 예제 1 : 중첩 트랜잭션이 없고, MemberRepository, LogRepository에서 각각 독릭된 트랜잭션 실행되는 예제
     */
    @Transactional
    public void joinV1(String username) {

        Member member = new Member(username);
        Log logMessage = new Log(username);

        log.info("===memberRepository 호출 시작===");
        memberRepository.save(member);
        log.info("===memberRepository 호출 종료===");

        log.info("===logRepository 호출 시작===");
        logRepository.save(logMessage);
        log.info("===logRepository 호출 종료===");
    }

    /**
     * 상황 : 로그 저장에 실패하면 사용자에게 회원 가입에 성공이 돼도, 에러 화면을 보여 주게 된다.
     * 그게 싫기 때문에 로그 저장 실패 시 try-catch로 잡아서, 사용자에게 에러 화면을 보여 주지 않기로 함
     */
    @Transactional
    public void joinV2(String username) {
        Member member = new Member(username);
        Log logMessage = new Log(username);

        log.info("===memberRepository 호출 시작===");
        memberRepository.save(member);
        log.info("===memberRepository 호출 종료===");


        log.info("===logRepository 호출 시작===");
        try{
            logRepository.save(logMessage);
        } catch (RuntimeException e) {
            // 로그 저장 실패 시, 이와 같이 콘솔에 logMessage를 남겨 나중에 DB에 복구하면 된다.
            log.info("log 저장에 실패했습니다. logMessage={}",logMessage.getMessage());
            log.info("정상 흐름 반환");
        }
        log.info("===logRepository 호출 종료===");
    }
}
