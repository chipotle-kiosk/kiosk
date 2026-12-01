import { useNavigate } from 'react-router-dom';
import { Button } from '../components/common/index.js';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import styles from './OrderStartPage.module.css';

// UI-01 주문 시작 (/)
// [주문 시작]을 누르면 이전 주문의 장바구니·회원 정보를 비우고 UI-02로 이동한다.
export default function OrderStartPage() {
  const navigate = useNavigate();
  const { reset } = useCart();

  const handleStart = () => {
    reset();
    navigate(ROUTES.ORDER_TYPE);
  };

  return (
    <div className={styles.root}>
      <div className={styles.decoTop} aria-hidden="true" />
      <div className={styles.decoBottom} aria-hidden="true" />

      <img className={styles.logo} src="/images/logo-chipotle.png" alt="치폴레 로고" />

      <div className={styles.hero}>
        <h1 className={styles.title}>환영합니다</h1>
        <p className={styles.subtitle}>
          신선한 재료로 완성하는
          <br />
          나만의 볼·부리또
        </p>
      </div>

      <div className={styles.action}>
        <Button fullWidth onClick={handleStart}>
          주문 시작
        </Button>
      </div>
    </div>
  );
}
