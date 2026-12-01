package com.kiosk.chipotle.demo.member;

import com.kiosk.chipotle.demo.member.dto.MemberResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    /** #6 멤버십 번호로 회원 조회. 앞자리 0을 보존하려고 문자열로 받는다 */
    @GetMapping("/{memberNo}")
    public MemberResponse get(@PathVariable("memberNo") String memberNo) {
        return memberService.get(memberNo);
    }
}
