import { createContext, useCallback, useContext, useMemo, useReducer, useRef } from 'react';
import { ITEM_TYPE, MAX_QUANTITY, MIN_QUANTITY } from '../constants/enums.js';

/*
 * 장바구니, 주문 유형, 회원 정보를 화면 상태로 관리한다. 서버 세션은 없고, 메모리에만 보관한다(새로고침하면 사라짐).
 *
 * 장바구니 항목(cartItem) 형태
 *   {
 *     cartItemId,                 // addItem이 생성 ('c1', 'c2', ...)
 *     itemType,                   // 'CUSTOM' | 'SIDE'
 *     itemName, quantity,         // quantity는 1~10
 *     unitPrice,                  // 화면 표시용. 서버로 보내지 않는다
 *     ingredientIds, ingredients, // CUSTOM
 *     sideMenuId,                 // SIDE
 *     sourceComboId,              // 선택
 *     imageUrl,                   // 선택. 장바구니 카드의 사진 (없으면 베이지 자리표시)
 *   }
 *
 * 회원 정보(member): { memberNo, maskedMemberNo, nickname, points } 또는 null
 * memberInput: UI-07에서 입력 중인 멤버십 번호(숫자 문자열). reset()으로 함께 지워진다.
 */

const initialState = { orderType: null, member: null, memberInput: '', items: [] };

function clampQuantity(value) {
  const n = Math.trunc(Number(value));
  if (!Number.isFinite(n)) return MIN_QUANTITY;
  return Math.min(MAX_QUANTITY, Math.max(MIN_QUANTITY, n));
}

function reducer(state, action) {
  switch (action.type) {
    case 'ADD_ITEM':
      return {
        ...state,
        items: [...state.items, { ...action.item, quantity: clampQuantity(action.item.quantity ?? 1) }],
      };
    case 'UPDATE_ITEM':
      return {
        ...state,
        items: state.items.map((item) => {
          if (item.cartItemId !== action.cartItemId) return item;
          const next = { ...item, ...action.patch, cartItemId: item.cartItemId };
          next.quantity = action.patch.quantity === undefined ? item.quantity : clampQuantity(action.patch.quantity);
          return next;
        }),
      };
    case 'CHANGE_QUANTITY':
      return {
        ...state,
        items: state.items.map((item) =>
          item.cartItemId === action.cartItemId ? { ...item, quantity: clampQuantity(action.quantity) } : item,
        ),
      };
    case 'REMOVE_ITEM':
      return { ...state, items: state.items.filter((item) => item.cartItemId !== action.cartItemId) };
    case 'CLEAR_ITEMS':
      return { ...state, items: [] };
    case 'SET_ORDER_TYPE':
      return { ...state, orderType: action.orderType };
    case 'SET_MEMBER':
      return { ...state, member: action.member };
    case 'CLEAR_MEMBER':
      return { ...state, member: null };
    case 'SET_MEMBER_INPUT':
      return { ...state, memberInput: action.memberInput };
    case 'RESET':
      return initialState;
    default:
      return state;
  }
}

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const [state, dispatch] = useReducer(reducer, initialState);
  const idCounter = useRef(0);

  // crypto.randomUUID는 http(LAN) 주소에서 쓸 수 없어 카운터로 id를 만든다.
  const addItem = useCallback((item) => {
    idCounter.current += 1;
    const cartItemId = `c${idCounter.current}`;
    dispatch({ type: 'ADD_ITEM', item: { ...item, cartItemId } });
    return cartItemId;
  }, []);

  const updateItem = useCallback((cartItemId, patch) => dispatch({ type: 'UPDATE_ITEM', cartItemId, patch }), []);
  const changeQuantity = useCallback((cartItemId, quantity) => dispatch({ type: 'CHANGE_QUANTITY', cartItemId, quantity }), []);
  const removeItem = useCallback((cartItemId) => dispatch({ type: 'REMOVE_ITEM', cartItemId }), []);
  const clearItems = useCallback(() => dispatch({ type: 'CLEAR_ITEMS' }), []);
  const setOrderType = useCallback((orderType) => dispatch({ type: 'SET_ORDER_TYPE', orderType }), []);
  const setMember = useCallback(
    ({ memberNo, maskedMemberNo, nickname, points }) =>
      dispatch({ type: 'SET_MEMBER', member: { memberNo, maskedMemberNo, nickname, points } }),
    [],
  );
  const clearMember = useCallback(() => dispatch({ type: 'CLEAR_MEMBER' }), []);
  const setMemberInput = useCallback((memberInput) => dispatch({ type: 'SET_MEMBER_INPUT', memberInput }), []);
  const reset = useCallback(() => dispatch({ type: 'RESET' }), []);

  const value = useMemo(() => {
    const totalQuantity = state.items.reduce((sum, item) => sum + item.quantity, 0);
    // 화면 표시용 합계. 최종 금액은 서버(POST /api/orders)가 계산한다.
    const totalAmount = state.items.reduce((sum, item) => sum + (Number(item.unitPrice) || 0) * item.quantity, 0);
    return {
      orderType: state.orderType,
      member: state.member,
      memberInput: state.memberInput,
      items: state.items,
      totalQuantity,
      totalAmount,
      addItem,
      updateItem,
      changeQuantity,
      removeItem,
      clearItems,
      setOrderType,
      setMember,
      clearMember,
      setMemberInput,
      reset,
    };
  }, [
    state,
    addItem,
    updateItem,
    changeQuantity,
    removeItem,
    clearItems,
    setOrderType,
    setMember,
    clearMember,
    setMemberInput,
    reset,
  ]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const context = useContext(CartContext);
  if (context === null) {
    throw new Error('useCart는 CartProvider 안에서만 사용할 수 있습니다.');
  }
  return context;
}

// POST /api/orders 요청 본문을 만든다. 가격과 메뉴명은 보내지 않는다. (API명세 3.7)
export function toOrderRequest({ orderType, member, items }) {
  return {
    orderType,
    memberNo: member?.memberNo ?? null,
    items: items.map((item) =>
      item.itemType === ITEM_TYPE.SIDE
        ? { itemType: ITEM_TYPE.SIDE, sideMenuId: item.sideMenuId, quantity: item.quantity }
        : { itemType: ITEM_TYPE.CUSTOM, ingredientIds: item.ingredientIds, quantity: item.quantity },
    ),
  };
}
