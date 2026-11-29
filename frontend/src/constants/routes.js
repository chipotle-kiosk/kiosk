// 화면 경로. 화면 간 이동은 이 상수와 함수를 사용한다.

export const ROUTES = {
  START: '/', // UI-01 주문 시작
  ORDER_TYPE: '/order-type', // UI-02 주문 유형 선택
  MENU: '/menu', // UI-03 메뉴 목록
  COMBO_DETAIL: '/combo/:comboId', // UI-04 추천 조합 상세
  CUSTOMIZE: '/customize', // UI-05 재료 선택
  CART: '/cart', // UI-06 장바구니
  MEMBERSHIP: '/membership', // UI-07 멤버십 조회
  PAYMENT: '/payment', // UI-08 결제
  COMPLETE: '/complete', // UI-09 주문 완료
  STAFF: '/staff', // UI-10 직원 주문 관리 (KioskFrame 밖, 전체 화면)
};

// UI-04 추천 조합 상세
export const comboDetailPath = (comboId) => `/combo/${comboId}`;

// UI-05 재료 선택 진입 규약
//   customizePath()                    빈 상태 (UI-03의 [직접 만들기])
//   customizePath({ comboId: 1 })      추천 재료 미리 선택 (UI-04의 [재료 변경])
//   customizePath({ editItem: 'c3' })  장바구니 항목 수정 (UI-06의 [수정])
export const customizePath = ({ comboId, editItem } = {}) => {
  const params = new URLSearchParams();
  if (comboId !== undefined && comboId !== null) params.set('comboId', String(comboId));
  if (editItem !== undefined && editItem !== null) params.set('editItem', String(editItem));
  const query = params.toString();
  return query ? `${ROUTES.CUSTOMIZE}?${query}` : ROUTES.CUSTOMIZE;
};
