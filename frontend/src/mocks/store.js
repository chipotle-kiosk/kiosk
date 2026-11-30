// 목 모드의 주문 메모리 저장소. 주문 목(orders.js)과 직원 목(staff.js)이 공유한다. 새로고침하면 초기화된다.
// 담당: UI-06~10
import { toIso, todayDate } from './helpers.js';
import { resolveName, validateSelection } from './menu.js';

// orderId -> 주문 레코드
//   { orderId, orderNo, orderDate, orderType, status, member, items, totalAmount, createdAt, updatedAt, payments }
export const orders = new Map();

let orderIdSeq = 100;
let orderItemIdSeq = 0;
let paymentIdSeq = 0;
let orderNoSeq = 20; // 시드 3건이 A021~A023을 쓰고, 다음 승인 주문은 A024부터

export const nextOrderId = () => ++orderIdSeq;
export const nextOrderItemId = () => ++orderItemIdSeq;
export const nextPaymentId = () => ++paymentIdSeq;
export function nextOrderNo() {
  orderNoSeq += 1;
  return `A${String(orderNoSeq).padStart(3, '0')}`;
}

// 직원 화면(UI-10) 개발용 시드 주문. API명세 3.10의 예시(A021~A023)와 같다.
function seed({ orderId, orderType, status, ingredientIds, quantity }) {
  const selection = validateSelection(ingredientIds);
  const { itemName } = resolveName(selection.items);
  const now = toIso();
  const subtotal = selection.price * quantity;
  orders.set(orderId, {
    orderId,
    orderNo: nextOrderNo(),
    orderDate: todayDate(),
    orderType,
    status,
    member: null,
    items: [
      {
        orderItemId: nextOrderItemId(),
        itemType: 'CUSTOM',
        itemName,
        sideMenuId: null,
        quantity,
        unitPrice: selection.price,
        subtotal,
        ingredients: selection.items.map(({ ingredientId, name, stepOrder, price }) => ({ ingredientId, name, stepOrder, price })),
      },
    ],
    totalAmount: subtotal,
    createdAt: now,
    updatedAt: now,
    payments: [{ paymentId: nextPaymentId(), method: 'CARD', amount: subtotal, result: 'APPROVED', attemptedAt: now }],
  });
}

seed({ orderId: 98, orderType: 'DINE_IN', status: 'READY', ingredientIds: [4, 5, 7, 11, 15, 17], quantity: 1 }); // A021
seed({ orderId: 99, orderType: 'TAKEOUT', status: 'COOKING', ingredientIds: [2, 6, 7, 10, 15, 17], quantity: 2 }); // A022
seed({ orderId: 100, orderType: 'DINE_IN', status: 'PAID', ingredientIds: [1, 6, 7, 9, 14, 16], quantity: 1 }); // A023
