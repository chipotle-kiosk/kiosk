import { formatPrice } from '../../utils/format.js';
import styles from './CartBar.module.css';

// UI-03 하단 장바구니 바. 캔버스 아래쪽에 고정된다(position: absolute). 누르면 onClick (UI-06으로 이동).
export default function CartBar({ count, total, onClick }) {
  return (
    <button type="button" className={styles.root} onClick={onClick}>
      <span className={styles.count}>장바구니 {count}개</span>
      <span className={styles.total}>{formatPrice(total)}</span>
    </button>
  );
}
