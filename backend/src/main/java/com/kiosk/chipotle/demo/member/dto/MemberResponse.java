package com.kiosk.chipotle.demo.member.dto;

/**
 * GET /api/members/{memberNo} 응답 (API명세 3.6). 원본 번호는 넣지 않고 마스킹한 번호만 응답한다.
 */
public record MemberResponse(String maskedMemberNo, String nickname, int points) {
}
