// API명세.md 6장의 열거형과 화면 공통 상수.

export const ORDER_TYPE = { DINE_IN: 'DINE_IN', TAKEOUT: 'TAKEOUT' };

export const ORDER_STATUS = {
  PENDING: 'PENDING', // 결제대기
  PAID: 'PAID', // 결제완료
  COOKING: 'COOKING', // 조리중
  READY: 'READY', // 준비완료
  PICKED_UP: 'PICKED_UP', // 수령완료
};

export const ITEM_TYPE = { CUSTOM: 'CUSTOM', SIDE: 'SIDE' };

export const SIDE_CATEGORY = { SIDE: 'SIDE', DRINK: 'DRINK' };

export const PAYMENT_METHOD = { CARD: 'CARD', EASY_PAY: 'EASY_PAY' };

export const PAYMENT_RESULT = {
  APPROVED: 'APPROVED',
  DECLINED: 'DECLINED',
  UNKNOWN: 'UNKNOWN',
};

// 1080x1920 세로형 키오스크 캔버스
export const KIOSK_WIDTH = 1080;
export const KIOSK_HEIGHT = 1920;

// 120초 무입력 시 주문 정보 초기화 (SR-09)
export const IDLE_TIMEOUT_MS = 120000;

// 장바구니 수량 범위 (UI-06, SR-05)
export const MIN_QUANTITY = 1;
export const MAX_QUANTITY = 10;
