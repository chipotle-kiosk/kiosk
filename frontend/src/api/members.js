// API명세 #6 (회원). 담당: UI-06~10
import * as mock from '../mocks/members.js';
import { USE_MOCK, request } from './client.js';

// #6 GET /api/members/{memberNo}  (8자리 숫자 문자열)
export const getMember = (memberNo) =>
  USE_MOCK ? mock.getMember(memberNo) : request('GET', `/members/${encodeURIComponent(memberNo)}`);
