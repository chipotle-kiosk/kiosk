package com.kiosk.chipotle.demo.domain.member.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "member_no", nullable = false, unique = true, length = 8)
    private String memberNo;

    @Column(nullable = false)
    private String nickname;

    @Column(nullable = false)
    private Integer points;
}