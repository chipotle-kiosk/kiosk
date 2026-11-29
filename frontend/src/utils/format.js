// 금액을 "12,800원" 형태로 표시한다.
export function formatPrice(amount) {
  const value = Number(amount);
  return `${(Number.isFinite(value) ? value : 0).toLocaleString('ko-KR')}원`;
}
