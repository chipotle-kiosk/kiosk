import { useCallback, useEffect, useState } from 'react';
import { changeOrderStatus, clearStaffKey, getStaffOrder, getStaffOrders, setStaffKey } from '../api/index.js';
import { Badge, Button, Card, RefreshIcon, ScreenTitle } from '../components/common/index.js';
import {
  ORDER_STATUS,
  ORDER_STATUS_LABEL,
  ORDER_TYPE_LABEL,
  STAFF_POLL_INTERVAL_MS,
} from '../constants/enums.js';
import { summarizeItems } from '../utils/orderText.js';
import styles from './StaffPage.module.css';

// 직원 키는 .env의 VITE_STAFF_KEY에서 읽는다. (별도 로그인 화면 없음)
const STAFF_KEY = import.meta.env.VITE_STAFF_KEY;

// 목록에 보여주는 상태와 순서. 수령완료는 목록에서 제외한다.
const STATUS_ORDER = [ORDER_STATUS.PAID, ORDER_STATUS.COOKING, ORDER_STATUS.READY];
const TONE = { PAID: 'red', COOKING: 'amber', READY: 'green' };

// 상태별 다음 단계: 버튼 글자와 바꿀 상태
const NEXT_STEP = {
  PAID: { to: ORDER_STATUS.COOKING, label: '조리 시작' },
  COOKING: { to: ORDER_STATUS.READY, label: '준비 완료' },
  READY: { to: ORDER_STATUS.PICKED_UP, label: '수령 완료' },
};

// 결제완료 → 조리중 → 준비완료 순, 같은 상태 안에서는 오래된 주문(주문 ID가 작은 쪽)이 위
function sortOrders(list) {
  return list
    .filter((order) => STATUS_ORDER.includes(order.status))
    .sort((a, b) => STATUS_ORDER.indexOf(a.status) - STATUS_ORDER.indexOf(b.status) || a.orderId - b.orderId);
}

// 오늘 날짜(YYYY-MM-DD, 이 컴퓨터의 시간대)
const todayString = () => new Date().toLocaleDateString('sv-SE');

// UI-10 직원 주문 관리 (/staff)
// KioskFrame 밖 전체 화면. 왼쪽 목록(5초마다 자동 새로고침), 오른쪽 상세와 상태 변경 버튼.
// 120초 무입력 초기화는 이 화면에 적용되지 않는다.
export default function StaffPage() {
  const [orders, setOrders] = useState([]);
  const [loaded, setLoaded] = useState(false);
  const [authError, setAuthError] = useState(!STAFF_KEY);
  const [listError, setListError] = useState(false);
  const [selectedId, setSelectedId] = useState(null);
  const [detail, setDetail] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');

  const refresh = useCallback(async () => {
    if (!STAFF_KEY) return;
    try {
      const { orders: list } = await getStaffOrders({ date: todayString() });
      setOrders(sortOrders(list));
      setLoaded(true);
      setListError(false);
      setAuthError(false);
    } catch (error) {
      // 갱신에 실패하면 기존 목록은 그대로 두고 안내만 보여준다.
      if (error?.status === 401 || error?.code === 'STAFF_AUTH_FAILED') setAuthError(true);
      else setListError(true);
    }
  }, []);

  // 처음 한 번 불러오고 이후 STAFF_POLL_INTERVAL_MS마다 다시 불러온다.
  useEffect(() => {
    if (!STAFF_KEY) return undefined;
    setStaffKey(STAFF_KEY);
    refresh();
    const timer = setInterval(refresh, STAFF_POLL_INTERVAL_MS);
    return () => {
      clearInterval(timer);
      clearStaffKey();
    };
  }, [refresh]);

  const selected = orders.find((order) => order.orderId === selectedId) ?? null;

  // 선택한 주문이 목록에서 사라지면(수령 완료 등) 선택을 해제한다.
  useEffect(() => {
    if (loaded && selectedId !== null && !orders.some((order) => order.orderId === selectedId)) {
      setSelectedId(null);
    }
  }, [loaded, orders, selectedId]);

  // 선택한 주문의 상세(재료 구성)는 선택이 바뀌거나 주문이 갱신됐을 때 다시 가져온다.
  const detailKey = selected ? `${selected.orderId}:${selected.updatedAt}` : null;
  useEffect(() => {
    if (detailKey === null) {
      setDetail(null);
      return undefined;
    }
    let ignore = false;
    getStaffOrder(selectedId)
      .then((data) => {
        if (!ignore) setDetail(data);
      })
      .catch(() => {
        if (!ignore) setDetail(null);
      });
    return () => {
      ignore = true;
    };
  }, [detailKey]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleSelect = (orderId) => {
    setSelectedId(orderId);
    setMessage('');
  };

  const handleAdvance = async () => {
    if (!selected || busy) return;
    const step = NEXT_STEP[selected.status];
    if (!step) return;
    setBusy(true);
    setMessage('');
    try {
      await changeOrderStatus(selected.orderId, selected.status, step.to);
    } catch (error) {
      if (error?.code === 'STATUS_CONFLICT') setMessage('다른 곳에서 이미 변경된 주문이에요');
      else if (error?.code === 'INVALID_STATUS_TRANSITION') setMessage('처리할 수 없는 상태예요');
      else setMessage('상태를 바꾸지 못했어요. 다시 시도해 주세요');
    } finally {
      await refresh();
      setBusy(false);
    }
  };

  if (authError) {
    return (
      <div className={styles.viewport}>
        <p className={styles.authError}>직원 키가 올바르지 않아요</p>
      </div>
    );
  }

  const ingredientsOf = (item) =>
    detail && detail.orderId === selected?.orderId
      ? (detail.items.find((detailItem) => detailItem.orderItemId === item.orderItemId)?.ingredients ?? [])
      : [];

  return (
    <div className={styles.viewport}>
      <div className={styles.stage}>
        <aside className={styles.left}>
          <div className={styles.leftHeader}>
            <ScreenTitle title="주문 관리" subtitle="직원 전용 · 고객 화면과 분리" />
            <button type="button" className={styles.refresh} aria-label="새로고침" onClick={refresh}>
              <RefreshIcon />
            </button>
          </div>
          {listError ? <p className={styles.listError}>목록을 불러오지 못했어요. 새로고침해 주세요</p> : null}

          <div className={styles.list}>
            {loaded && orders.length === 0 ? <p className={styles.empty}>처리할 주문이 없어요</p> : null}
            {orders.map((order) => (
              <Card
                key={order.orderId}
                selected={order.orderId === selectedId}
                onClick={() => handleSelect(order.orderId)}
              >
                <span className={styles.orderRow}>
                  <span className={styles.orderMain}>
                    <span className={styles.orderHead}>
                      <span className={styles.orderNo}>{order.orderNo}</span>
                      <span className={styles.orderType}>{ORDER_TYPE_LABEL[order.orderType]}</span>
                    </span>
                    <span className={styles.orderSummary}>{summarizeItems(order.items)}</span>
                  </span>
                  <Badge tone={TONE[order.status]}>{ORDER_STATUS_LABEL[order.status]}</Badge>
                </span>
              </Card>
            ))}
          </div>
        </aside>

        <section className={styles.right}>
          {selected ? (
            <>
              <div className={styles.detailHead}>
                <h2 className={styles.detailNo}>{selected.orderNo}</h2>
                <Badge tone={TONE[selected.status]}>{ORDER_STATUS_LABEL[selected.status]}</Badge>
              </div>
              <p className={styles.detailType}>{ORDER_TYPE_LABEL[selected.orderType]} 주문</p>

              <Card className={styles.composition}>
                <span className={styles.compositionBody}>
                  <span className={styles.compositionLabel}>주문 구성</span>
                  {(detail && detail.orderId === selected.orderId ? detail.items : selected.items).map((item, index) => {
                    const ingredients = ingredientsOf(item);
                    return (
                      <span key={item.orderItemId ?? index} className={styles.line}>
                        <span className={styles.lineTop}>
                          <span className={styles.lineName}>{item.itemName}</span>
                          <span className={styles.lineQty}>×{item.quantity}</span>
                        </span>
                        {ingredients.length > 0 ? (
                          <span className={styles.lineIngredients}>
                            {ingredients.map((ingredient) => ingredient.name).join(' · ')}
                          </span>
                        ) : null}
                      </span>
                    );
                  })}
                </span>
              </Card>

              <div className={styles.actions}>
                {message ? (
                  <p className={styles.message} role="alert">
                    {message}
                  </p>
                ) : null}
                <Button fullWidth disabled={busy} onClick={handleAdvance}>
                  {NEXT_STEP[selected.status]?.label}
                </Button>
              </div>
            </>
          ) : (
            <p className={styles.placeholder}>주문을 선택해 주세요</p>
          )}
        </section>
      </div>
    </div>
  );
}
