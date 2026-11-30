// API명세 #10~#12 목. 담당: UI-06~10
// 직원 키가 설정되어 있지 않으면 401을 던진다. (키 값은 검사하지 않는다)
import { hasStaffKey } from '../api/client.js';
import { apiError, toIso } from './helpers.js';
import { orders } from './store.js';

const STATUSES = ['PENDING', 'PAID', 'COOKING', 'READY', 'PICKED_UP'];
const NEXT_STATUS = { PAID: 'COOKING', COOKING: 'READY', READY: 'PICKED_UP' };

function requireStaff() {
  if (!hasStaffKey()) {
    throw apiError(401, 'STAFF_AUTH_FAILED', '직원 키가 없거나 올바르지 않아요.');
  }
}

function findStaffOrder(orderId) {
  const id = Number(orderId);
  if (!Number.isInteger(id)) throw apiError(400, 'INVALID_REQUEST', '주문 ID 형식이 올바르지 않아요.');
  const order = orders.get(id);
  // 직원에게 PENDING 주문은 없는 것으로 본다.
  if (!order || order.status === 'PENDING') throw apiError(404, 'ORDER_NOT_FOUND', '없는 주문이에요.');
  return order;
}

// GET /api/staff/orders
export async function getStaffOrders({ status, date } = {}) {
  requireStaff();
  if (status !== undefined && status !== null && status !== '') {
    if (!STATUSES.includes(status) || status === 'PENDING') {
      throw apiError(400, 'INVALID_REQUEST', 'status는 PAID, COOKING, READY, PICKED_UP 중 하나여야 해요.');
    }
  }
  if (date !== undefined && date !== null && date !== '' && !/^\d{4}-\d{2}-\d{2}$/.test(date)) {
    throw apiError(400, 'INVALID_REQUEST', 'date는 YYYY-MM-DD 형식이어야 해요.');
  }

  const list = [...orders.values()]
    .filter((order) => order.status !== 'PENDING')
    .filter((order) => !status || order.status === status)
    .filter((order) => !date || order.orderDate === date)
    .sort((a, b) => (a.orderDate === b.orderDate ? b.orderNo.localeCompare(a.orderNo) : b.orderDate.localeCompare(a.orderDate)));

  return {
    orders: list.map((order) => ({
      orderId: order.orderId,
      orderNo: order.orderNo,
      orderType: order.orderType,
      status: order.status,
      totalAmount: order.totalAmount,
      items: order.items.map(({ itemName, quantity }) => ({ itemName, quantity })),
      updatedAt: order.updatedAt,
    })),
  };
}

// GET /api/staff/orders/{orderId}
export async function getStaffOrder(orderId) {
  requireStaff();
  const order = findStaffOrder(orderId);
  return {
    orderId: order.orderId,
    orderNo: order.orderNo,
    orderType: order.orderType,
    status: order.status,
    totalAmount: order.totalAmount,
    items: order.items.map(({ orderItemId, itemType, itemName, quantity, ingredients }) => ({
      orderItemId,
      itemType,
      itemName,
      quantity,
      ingredients: ingredients.map(({ name, stepOrder }) => ({ name, stepOrder })),
    })),
    createdAt: order.createdAt,
    updatedAt: order.updatedAt,
  };
}

// PATCH /api/staff/orders/{orderId}/status  (본문: { from, to })
export async function changeOrderStatus(orderId, from, to) {
  requireStaff();
  if (!STATUSES.includes(from) || !STATUSES.includes(to)) {
    throw apiError(400, 'INVALID_REQUEST', 'from, to는 주문 상태 값이어야 해요.');
  }
  const order = findStaffOrder(orderId);
  if (NEXT_STATUS[from] !== to) {
    throw apiError(422, 'INVALID_STATUS_TRANSITION', '허용되지 않는 상태 변경이에요.');
  }
  if (order.status !== from) {
    throw apiError(409, 'STATUS_CONFLICT', '다른 직원이 먼저 상태를 변경했어요. 최신 상태를 확인해 주세요.', {
      data: { orderId: order.orderId, currentStatus: order.status },
    });
  }
  order.status = to;
  order.updatedAt = toIso();
  return { orderId: order.orderId, orderNo: order.orderNo, status: order.status, updatedAt: order.updatedAt };
}
