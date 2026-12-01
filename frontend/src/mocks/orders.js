// API명세 #7~#9 목. 담당: UI-06~10
//  - 결제: 기본은 승인. 총액이 100,000원 이상이면 402 거절(한도 초과(모의)).
//  - 총액이 정확히 99,999원이거나 VITE_MOCK_PAYMENT_UNKNOWN=true 이면 503 결과 불명확(UNKNOWN).
import { MAX_QUANTITY, MIN_QUANTITY } from '../constants/enums.js';
import { SIDE_MENUS } from './data.js';
import { apiError, makeViolation, toIso, todayDate } from './helpers.js';
import { findMember } from './members.js';
import { validateSelection } from './menu.js';
import { nextOrderId, nextOrderItemId, nextOrderNo, nextPaymentId, orders } from './store.js';

const DECLINE_THRESHOLD = 100000;
const UNKNOWN_AMOUNT = 99999; // 합계가 정확히 이 금액이면 결과 불명확(503). 목 가격으로는 만들 수 없으니 환경변수로도 재현할 수 있다.
const ORDER_TYPES = ['DINE_IN', 'TAKEOUT'];
const PAYMENT_METHODS = ['CARD', 'EASY_PAY'];

const badRequest = (message) => apiError(400, 'INVALID_REQUEST', message);

function findOrder(orderId) {
  const id = Number(orderId);
  if (!Number.isInteger(id)) throw badRequest('주문 ID 형식이 올바르지 않아요.');
  const order = orders.get(id);
  if (!order) throw apiError(404, 'ORDER_NOT_FOUND', '없는 주문이에요.');
  return order;
}

// POST /api/orders
export async function createOrder(body) {
  if (!body || typeof body !== 'object') throw badRequest('요청 본문이 올바르지 않아요.');
  const { orderType, memberNo, items } = body;
  if (!ORDER_TYPES.includes(orderType)) throw badRequest('orderType은 DINE_IN 또는 TAKEOUT이어야 해요.');
  if (!Array.isArray(items) || items.length === 0) throw badRequest('items는 1개 이상이어야 해요.');
  const hasMemberNo = memberNo !== undefined && memberNo !== null;
  if (hasMemberNo && !/^\d{8}$/.test(String(memberNo))) throw badRequest('memberNo는 8자리 숫자여야 해요.');

  const violations = [];

  let member = null;
  if (hasMemberNo) {
    const found = findMember(String(memberNo));
    if (found) {
      member = { memberNo: found.memberNo, maskedMemberNo: found.maskedMemberNo, nickname: found.nickname };
    } else {
      violations.push(makeViolation({ code: 'MEMBER_NOT_FOUND', message: '없는 멤버십 번호예요.' }));
    }
  }

  const built = [];
  items.forEach((item, index) => {
    if (!item || typeof item !== 'object') throw badRequest('items 항목이 올바르지 않아요.');
    const { itemType, quantity } = item;
    if (!Number.isInteger(quantity)) throw badRequest('quantity는 정수여야 해요.');
    if (quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
      violations.push(
        makeViolation({ code: 'QUANTITY_OUT_OF_RANGE', message: '수량은 1~10개까지 가능해요.', itemIndex: index }),
      );
    }

    if (itemType === 'CUSTOM') {
      if (!Array.isArray(item.ingredientIds) || item.ingredientIds.length === 0) {
        throw badRequest('CUSTOM 항목에는 ingredientIds가 필요해요.');
      }
      const selection = validateSelection(item.ingredientIds);
      selection.violations.forEach((v) => violations.push({ ...v, itemIndex: index }));
      built.push({
        itemType: 'CUSTOM',
        itemName: selection.itemName,
        sideMenuId: null,
        quantity,
        unitPrice: selection.price,
        ingredients: selection.items.map(({ ingredientId, name, stepOrder, price }) => ({ ingredientId, name, stepOrder, price })),
      });
    } else if (itemType === 'SIDE') {
      const menu = SIDE_MENUS.find((m) => m.sideMenuId === item.sideMenuId);
      if (!menu) {
        violations.push(
          makeViolation({ code: 'SIDE_MENU_NOT_FOUND', message: '없는 사이드·음료예요.', itemIndex: index, sideMenuId: item.sideMenuId ?? null }),
        );
        return;
      }
      if (!menu.available) {
        violations.push(
          makeViolation({ code: 'SIDE_MENU_UNAVAILABLE', message: `${menu.name}은(는) 품절이에요.`, itemIndex: index, sideMenuId: menu.sideMenuId }),
        );
      }
      built.push({
        itemType: 'SIDE',
        itemName: menu.name,
        sideMenuId: menu.sideMenuId,
        quantity,
        unitPrice: menu.price,
        ingredients: [],
      });
    } else {
      throw badRequest('itemType은 CUSTOM 또는 SIDE여야 해요.');
    }
  });

  if (violations.length > 0) {
    throw apiError(422, 'ORDER_VALIDATION_FAILED', '주문 내용을 확인해 주세요.', { details: violations });
  }

  const orderItems = built.map((item) => ({
    orderItemId: nextOrderItemId(),
    ...item,
    subtotal: item.unitPrice * item.quantity,
  }));
  const now = toIso();
  const order = {
    orderId: nextOrderId(),
    orderNo: null,
    orderDate: todayDate(),
    orderType,
    status: 'PENDING',
    member,
    items: orderItems,
    totalAmount: orderItems.reduce((sum, item) => sum + item.subtotal, 0),
    createdAt: now,
    updatedAt: now,
    payments: [],
  };
  orders.set(order.orderId, order);

  return {
    orderId: order.orderId,
    orderNo: null,
    orderType: order.orderType,
    status: order.status,
    member: member ? { maskedMemberNo: member.maskedMemberNo, nickname: member.nickname } : null,
    items: structuredClone(orderItems),
    totalAmount: order.totalAmount,
    createdAt: order.createdAt,
  };
}

// POST /api/orders/{orderId}/payments
export async function requestPayment(orderId, method) {
  if (!PAYMENT_METHODS.includes(method)) throw badRequest('method는 CARD 또는 EASY_PAY여야 해요.');
  const order = findOrder(orderId);
  if (order.status !== 'PENDING') {
    throw apiError(409, 'ORDER_NOT_PAYABLE', '이미 결제되었거나 결제할 수 없는 주문이에요.', {
      data: { orderStatus: order.status },
    });
  }

  const attemptedAt = toIso();
  const record = { paymentId: nextPaymentId(), method, amount: order.totalAmount, attemptedAt };
  const dataFor = (result, extra = {}) => ({
    paymentId: record.paymentId,
    orderId: order.orderId,
    orderStatus: 'PENDING',
    result,
    ...extra,
  });

  if (import.meta.env.VITE_MOCK_PAYMENT_UNKNOWN === 'true' || order.totalAmount === UNKNOWN_AMOUNT) {
    order.payments.push({ ...record, result: 'UNKNOWN' });
    throw apiError(503, 'PAYMENT_RESULT_UNKNOWN', '결제 결과를 확인하지 못했어요. 주문 상태를 확인한 뒤 다시 시도해 주세요.', {
      retryable: true,
      data: dataFor('UNKNOWN'),
    });
  }

  if (order.totalAmount >= DECLINE_THRESHOLD) {
    order.payments.push({ ...record, result: 'DECLINED', declineReason: '한도 초과(모의)' });
    throw apiError(402, 'PAYMENT_DECLINED', '결제가 거절되었어요. 다시 시도하거나 이전 화면으로 돌아가 주세요.', {
      retryable: true,
      data: dataFor('DECLINED', { declineReason: '한도 초과(모의)' }),
    });
  }

  // 승인: 주문번호를 부여하고 PAID로 바꾼다. order_date는 승인일로 갱신한다.
  order.payments.push({ ...record, result: 'APPROVED' });
  order.status = 'PAID';
  order.orderNo = nextOrderNo();
  order.orderDate = todayDate();
  order.updatedAt = attemptedAt;

  return {
    paymentId: record.paymentId,
    orderId: order.orderId,
    orderNo: order.orderNo,
    orderType: order.orderType,
    orderStatus: order.status,
    method,
    amount: order.totalAmount,
    result: 'APPROVED',
    attemptedAt,
  };
}

// GET /api/orders/{orderId}
export async function getOrder(orderId) {
  const order = findOrder(orderId);
  const last = order.payments[order.payments.length - 1];
  return {
    orderId: order.orderId,
    orderNo: order.orderNo,
    orderType: order.orderType,
    status: order.status,
    totalAmount: order.totalAmount,
    items: order.items.map(({ orderItemId, itemType, itemName, quantity, unitPrice, subtotal }) => ({
      orderItemId,
      itemType,
      itemName,
      quantity,
      unitPrice,
      subtotal,
    })),
    lastPayment: last
      ? { paymentId: last.paymentId, method: last.method, amount: last.amount, result: last.result, attemptedAt: last.attemptedAt }
      : null,
  };
}
