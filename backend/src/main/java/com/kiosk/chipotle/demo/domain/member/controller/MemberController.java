package com.kiosk.chipotle.demo.domain.member.controller;

import com.kiosk.chipotle.demo.domain.member.dto.MemberResponse;
import com.kiosk.chipotle.demo.domain.member.service.MemberService;
import com.kiosk.chipotle.demo.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/{memberNo}")
    public ResponseEntity<ApiResponse<MemberResponse>> getMember(@PathVariable String memberNo) {
        MemberResponse response = memberService.getMemberByMemberNo(memberNo);
        return ResponseEntity.ok(ApiResponse.ok("회원 조회에 성공하였습니다.", response));
    }
}