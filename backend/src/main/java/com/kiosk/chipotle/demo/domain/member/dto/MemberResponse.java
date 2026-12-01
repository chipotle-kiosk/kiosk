package com.kiosk.chipotle.demo.domain.member.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MemberResponse {
    private Long memberId;
    private String maskedMemberNo;
    private String nickname;
    private Integer points;
}