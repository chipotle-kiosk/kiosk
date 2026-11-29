// API명세 #7~#9 (주문, 결제). 담당: UI-06~10
import * as mock from '../mocks/orders.js';
import { USE_MOCK, request } from './client.js';

// #7 POST /api/orders  (본문은 CartContext의 toOrderRequest로 만든다. 가격은 보내지 않는다)
export const createOrder = (orderRequest) =>
  USE_MOCK ? mock.createOrder(orderRequest) : request('POST', '/orders', { body: orderRequest });

// #8 POST /api/orders/{orderId}/payments  (method: 'CARD' | 'EASY_PAY')
// 거절(402 PAYMENT_DECLINED), 결과 불명확(503 PAYMENT_RESULT_UNKNOWN)은 ApiError로 던져지며 data에 결제 정보가 있다.
export const requestPayment = (orderId, method) =>
  USE_MOCK
    ? mock.requestPayment(orderId, method)
    : request('POST', `/orders/${encodeURIComponent(orderId)}/payments`, { body: { method } });

// #9 GET /api/orders/{orderId}
export const getOrder = (orderId) =>
  USE_MOCK ? mock.getOrder(orderId) : request('GET', `/orders/${encodeURIComponent(orderId)}`);
