package com.kiosk.chipotle.demo.member;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 회원 조회 (API명세 3.6). 조회 전용이다. SQL은 파라미터 바인딩(Prepared Statement)을 쓴다.
 */
@Repository
public class MemberRepository {

    private final JdbcClient jdbc;

    public MemberRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record MemberRow(String memberNo, String nickname, int points) {
    }

    public Optional<MemberRow> findByMemberNo(String memberNo) {
        return jdbc.sql("SELECT member_no, nickname, points FROM member WHERE member_no = :memberNo")
                .param("memberNo", memberNo)
                .query((rs, n) -> new MemberRow(
                        rs.getString("member_no"),
                        rs.getString("nickname"),
                        rs.getInt("points")))
                .optional();
    }
}
