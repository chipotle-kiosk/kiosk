package com.kiosk.chipotle.demo.domain.member.service;

import com.kiosk.chipotle.demo.domain.member.dto.MemberResponse;
import com.kiosk.chipotle.demo.domain.member.entity.Member;
import com.kiosk.chipotle.demo.domain.member.repository.MemberRepository;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private static final Pattern MEMBER_NO_PATTERN = Pattern.compile("^[0-9]{8}$");
    private final MemberRepository memberRepository;

    public MemberResponse getMemberByMemberNo(String memberNo) {
        if (memberNo == null || !MEMBER_NO_PATTERN.matcher(memberNo).matches()) {
            throw new BusinessException(ErrorCode.INVALID_MEMBER_NO_FORMAT);
        }

        Member member = memberRepository.findByMemberNo(memberNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        String masked = maskMemberNo(member.getMemberNo());

        return MemberResponse.builder()
                .memberId(member.getMemberId())
                .maskedMemberNo(masked)
                .nickname(member.getNickname())
                .points(member.getPoints())
                .build();
    }

    private String maskMemberNo(String raw) {
        return raw.substring(0, 2) + "****" + raw.substring(6, 8);
    }
}