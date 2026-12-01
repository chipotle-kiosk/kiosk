package com.kiosk.chipotle.demo.member;

import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.member.dto.MemberResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/**
 * 멤버십 번호로 회원 조회 (API명세 3.6). 가입, 포인트 사용·적립은 없다.
 * 멤버십 번호는 로그에 남기지 않는다.
 */
@Service
public class MemberService {

    private static final Pattern MEMBER_NO = Pattern.compile("^[0-9]{8}$");

    private final MemberRepository repository;

    public MemberService(MemberRepository repository) {
        this.repository = repository;
    }

    /** 8자리 숫자가 아니면 400 INVALID_MEMBER_NO, 없으면 404 MEMBER_NOT_FOUND */
    @Transactional(readOnly = true)
    public MemberResponse get(String memberNo) {
        if (memberNo == null || !MEMBER_NO.matcher(memberNo).matches()) {
            throw new BusinessException(ErrorCode.INVALID_MEMBER_NO);
        }
        return repository.findByMemberNo(memberNo)
                .map(m -> new MemberResponse(mask(m.memberNo()), m.nickname(), m.points()))
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }

    // "12345678" → "•••• 5678"
    static String mask(String memberNo) {
        return "•••• " + memberNo.substring(memberNo.length() - 4);
    }
}
