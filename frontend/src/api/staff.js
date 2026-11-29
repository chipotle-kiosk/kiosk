// API명세 #10~#12 (직원). 담당: UI-06~10
// 모두 X-Staff-Key 헤더가 필요하다. 키는 setStaffKey(key)로 설정한다. (client.js)
import * as mock from '../mocks/staff.js';
import { USE_MOCK, request } from './client.js';

// #10 GET /api/staff/orders  (status, date 선택. 기본 조회 조건은 status <> 'PENDING')
export const getStaffOrders = ({ status, date } = {}) =>
  USE_MOCK
    ? mock.getStaffOrders({ status, date })
    : request('GET', '/staff/orders', { query: { status, date }, staff: true });

// #11 GET /api/staff/orders/{orderId}
export const getStaffOrder = (orderId) =>
  USE_MOCK
    ? mock.getStaffOrder(orderId)
    : request('GET', `/staff/orders/${encodeURIComponent(orderId)}`, { staff: true });

// #12 PATCH /api/staff/orders/{orderId}/status  (예: from 'PAID', to 'COOKING')
export const changeOrderStatus = (orderId, from, to) =>
  USE_MOCK
    ? mock.changeOrderStatus(orderId, from, to)
    : request('PATCH', `/staff/orders/${encodeURIComponent(orderId)}/status`, {
        body: { from, to },
        staff: true,
      });
