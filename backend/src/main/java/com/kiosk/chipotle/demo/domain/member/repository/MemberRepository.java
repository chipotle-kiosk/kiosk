package com.kiosk.chipotle.demo.domain.member.repository;

import com.kiosk.chipotle.demo.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByMemberNo(String memberNo);
}