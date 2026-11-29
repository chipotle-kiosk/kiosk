// API명세 #6 목. 담당: UI-06~10
import { MEMBERS } from './data.js';
import { apiError } from './helpers.js';

export const maskMemberNo = (memberNo) => `•••• ${String(memberNo).slice(-4)}`;

export function findMember(memberNo) {
  const member = MEMBERS.find((m) => m.memberNo === memberNo);
  return member ? { ...member, maskedMemberNo: maskMemberNo(member.memberNo) } : null;
}

// GET /api/members/{memberNo}
export async function getMember(memberNo) {
  if (!/^\d{8}$/.test(String(memberNo))) {
    throw apiError(400, 'INVALID_MEMBER_NO', '멤버십 번호는 8자리 숫자예요.');
  }
  const member = findMember(String(memberNo));
  if (!member) {
    throw apiError(404, 'MEMBER_NOT_FOUND', '없는 멤버십 번호예요. 다시 입력하거나 비회원으로 진행해 주세요.');
  }
  return { maskedMemberNo: member.maskedMemberNo, nickname: member.nickname, points: member.points };
}
