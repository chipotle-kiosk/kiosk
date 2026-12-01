import { useEffect } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Button, Card, CheckIcon, ScreenTitle } from '../components/common/index.js';
import { COMPLETE_AUTO_RETURN_MS, ORDER_TYPE_LABEL } from '../constants/enums.js';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import { formatPrice } from '../utils/format.js';
import styles from './CompletePage.module.css';

// UI-09 주문 완료 (/complete)
//  - UI-08이 결제 승인 후 history를 교체하며 { orderNo, orderType, amount }를 state로 넘겨 준다.
//  - 이 화면에 들어오면 장바구니·회원 정보를 비운다. 그래서 뒤로가기로 UI-07/08에 가도 장바구니가 비어 있어
//    다시 결제할 수 없다.
//  - 주문번호는 서버가 준 값을 그대로 보여준다.
//  - COMPLETE_AUTO_RETURN_MS(constants/enums.js) 뒤에 자동으로 UI-01로 돌아간다.
export default function CompletePage() {
  const navigate = useNavigate();
  const { state } = useLocation();
  const { reset } = useCart();

  useEffect(() => {
    reset();
  }, [reset]);

  useEffect(() => {
    const timer = setTimeout(() => navigate(ROUTES.START, { replace: true }), COMPLETE_AUTO_RETURN_MS);
    return () => clearTimeout(timer);
  }, [navigate]);

  // 결제 없이 직접 들어온 경우
  if (!state?.orderNo) {
    return <Navigate to={ROUTES.START} replace />;
  }

  const typeLabel = ORDER_TYPE_LABEL[state.orderType] ?? '';

  const handleHome = () => {
    reset();
    navigate(ROUTES.START, { replace: true });
  };

  return (
    <div className={styles.root}>
      <span className={styles.circle} aria-hidden="true">
        <CheckIcon strokeWidth={3} />
      </span>

      <div className={styles.title}>
        <ScreenTitle title="주문이 완료됐어요" subtitle={`${typeLabel} 주문 · 모의 결제 승인`} />
      </div>

      <div className={styles.number}>
        <p className={styles.numberLabel}>주문번호</p>
        <p className={styles.numberValue}>{state.orderNo}</p>
      </div>

      <Card className={styles.info}>
        <span className={styles.infoBody}>
          <span className={styles.infoRow}>
            <span className={styles.infoLabel}>주문 유형</span>
            <span className={styles.infoValue}>{typeLabel}</span>
          </span>
          <span className={styles.infoRow}>
            <span className={styles.infoLabel}>결제 금액</span>
            <span className={styles.infoValue}>{formatPrice(state.amount)}</span>
          </span>
        </span>
      </Card>

      <div className={styles.footer}>
        <Button fullWidth onClick={handleHome}>
          처음으로
        </Button>
      </div>
    </div>
  );
}
