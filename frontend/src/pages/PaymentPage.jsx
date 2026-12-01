import { useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { createOrder, getOrder, requestPayment } from '../api/index.js';
import {
  BackButton,
  Button,
  Card,
  CheckMark,
  CircleAlertIcon,
  CreditCardIcon,
  ScreenTitle,
  SmartphoneIcon,
} from '../components/common/index.js';
import { PAYMENT_METHOD } from '../constants/enums.js';
import { ROUTES } from '../constants/routes.js';
import { toOrderRequest, useCart } from '../context/CartContext.jsx';
import { formatPrice } from '../utils/format.js';
import { summarizeItems } from '../utils/orderText.js';
import styles from './PaymentPage.module.css';

const METHODS = [
  { value: PAYMENT_METHOD.CARD, Icon: CreditCardIcon, title: '카드' },
  { value: PAYMENT_METHOD.EASY_PAY, Icon: SmartphoneIcon, title: '간편결제' },
];

const MESSAGES = {
  declined: '결제가 거절됐어요. 장바구니를 확인하고 다시 시도해 주세요',
  unknown: '결제 결과를 확인할 수 없어요. 직원에게 문의해 주세요',
  network: '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요',
};

// 오류를 화면에 보여줄 안내({ text, backToCart })로 바꾼다.
function toFeedback(error) {
  if (error?.status === 402 || error?.code === 'PAYMENT_DECLINED') return { text: MESSAGES.declined };
  if (error?.status === 503 || error?.code === 'PAYMENT_RESULT_UNKNOWN') return { text: MESSAGES.unknown };
  if (error?.status === 422 || error?.code === 'ORDER_VALIDATION_FAILED') {
    const detail = (error.details ?? []).map((violation) => violation.message).filter(Boolean).join(' ');
    return { text: detail || error.message || '주문 내용을 확인해 주세요.', backToCart: true };
  }
  return { text: MESSAGES.network };
}

// UI-08 결제 (/payment)
//  [결제] → 주문 생성(POST /api/orders) → 결제 요청(POST /api/orders/{id}/payments) 순서로 호출한다.
//  - 승인: UI-09로 이동(이 화면은 history에서 교체해서 뒤로가기로 돌아와 다시 결제할 수 없다)
//  - 402 거절 / 503 결과 불명확 / 422 검증 실패 / 그 밖의 오류: 안내를 보여주고 장바구니·선택은 유지한다.
//  - 같은 화면에서 다시 시도하면 이미 만든 주문(orderId)을 재사용해 결제만 다시 요청한다.
export default function PaymentPage() {
  const navigate = useNavigate();
  const { items, orderType, member, totalAmount } = useCart();
  const [method, setMethod] = useState(PAYMENT_METHOD.CARD);
  const [paying, setPaying] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const createdOrder = useRef(null); // { key, orderId }

  if (items.length === 0) {
    return <Navigate to={orderType ? ROUTES.MENU : ROUTES.START} replace />;
  }

  const goComplete = ({ orderNo, orderType: type, amount }) =>
    navigate(ROUTES.COMPLETE, { replace: true, state: { orderNo, orderType: type, amount } });

  const handlePay = async () => {
    if (paying) return;
    setPaying(true);
    setFeedback(null);

    let orderId = null;
    try {
      const request = toOrderRequest({ orderType, member, items });
      const key = JSON.stringify(request);
      if (createdOrder.current?.key === key) {
        orderId = createdOrder.current.orderId;
      } else {
        const order = await createOrder(request);
        orderId = order.orderId;
        createdOrder.current = { key, orderId };
      }
      const payment = await requestPayment(orderId, method);
      goComplete({ orderNo: payment.orderNo, orderType: payment.orderType, amount: payment.amount });
    } catch (error) {
      // 결과를 못 받은 뒤 다시 시도했는데 이미 결제된 주문이면, 상태를 확인해서 완료 화면으로 보낸다.
      if (error?.code === 'ORDER_NOT_PAYABLE' && orderId !== null) {
        try {
          const order = await getOrder(orderId);
          if (order.status !== 'PENDING' && order.orderNo) {
            goComplete({ orderNo: order.orderNo, orderType: order.orderType, amount: order.totalAmount });
            return;
          }
        } catch {
          // 상태를 확인하지 못하면 아래 안내를 보여준다.
        }
      }
      setFeedback(toFeedback(error));
    } finally {
      setPaying(false);
    }
  };

  const handleBack = () => {
    if (!paying) navigate(ROUTES.CART);
  };

  return (
    <div className={styles.root}>
      <BackButton onClick={handleBack} />

      <ScreenTitle title="결제해 주세요" subtitle="모의 결제 · 실제 청구 없음" />

      <Card className={styles.summary}>
        <span className={styles.summaryRow}>
          <span className={styles.summaryText}>{summarizeItems(items)}</span>
          <span className={styles.summaryTotal}>{formatPrice(totalAmount)}</span>
        </span>
      </Card>

      <p className={styles.label}>결제 수단</p>

      <div className={styles.methods}>
        {METHODS.map(({ value, Icon, title }) => (
          <Card
            key={value}
            className={styles.method}
            selected={method === value}
            onClick={() => {
              if (!paying) setMethod(value);
            }}
          >
            <span className={styles.methodRow}>
              <span className={styles.methodIcon} aria-hidden="true">
                <Icon />
              </span>
              <span className={styles.methodText}>
                <span className={styles.methodTitle}>{title}</span>
                <span className={styles.methodSub}>모의 결제</span>
              </span>
              {method === value ? <CheckMark checked shape="circle" /> : null}
            </span>
          </Card>
        ))}
      </div>

      <div className={styles.notice}>
        <span className={styles.noticeIcon} aria-hidden="true">
          <CircleAlertIcon />
        </span>
        <span>실제 결제 정보 입력 없이 진행되는 모의 결제예요</span>
      </div>

      {feedback ? (
        <div className={styles.feedback} role="alert">
          <p className={styles.feedbackText}>{feedback.text}</p>
          {feedback.backToCart ? (
            <Button variant="secondary" fullWidth onClick={() => navigate(ROUTES.CART)}>
              장바구니로 돌아가기
            </Button>
          ) : null}
        </div>
      ) : null}

      <div className={styles.footer}>
        <Button fullWidth disabled={paying} onClick={handlePay}>
          {paying ? '결제 중...' : `${formatPrice(totalAmount)} 결제`}
        </Button>
      </div>
    </div>
  );
}
