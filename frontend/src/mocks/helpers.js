// 목 공용 도구. 오류 객체, 위반 항목, 시각 헬퍼.
import { ApiError } from '../api/client.js';

export const clone = (value) => structuredClone(value);

// 서버 오류 응답과 같은 ApiError를 만든다.
export function apiError(status, code, message, { retryable = false, details = [], data = null } = {}) {
  return new ApiError({ status, code, message, retryable, details, data });
}

// API명세 4.2 위반 항목. 값이 없는 필드는 null로 채운다.
export function makeViolation({
  code,
  message,
  itemIndex = null,
  groupId = null,
  ingredientId = null,
  sideMenuId = null,
  min = null,
  max = null,
  selected = null,
}) {
  return { code, message, itemIndex, groupId, ingredientId, sideMenuId, min, max, selected };
}

const pad = (n) => String(n).padStart(2, '0');

// 예: 2026-11-29T12:30:15+09:00 (실행 환경의 시간대 기준)
export function toIso(date = new Date()) {
  const offset = -date.getTimezoneOffset();
  const sign = offset >= 0 ? '+' : '-';
  const abs = Math.abs(offset);
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}` +
    `${sign}${pad(Math.floor(abs / 60))}:${pad(abs % 60)}`
  );
}

export const todayDate = () => toIso().slice(0, 10);
