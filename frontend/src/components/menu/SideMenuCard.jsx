import { useState } from 'react';
import { MAX_QUANTITY, MIN_QUANTITY } from '../../constants/enums.js';
import { formatPrice } from '../../utils/format.js';
import { Badge, Card } from '../common/index.js';
import Thumbnail from './Thumbnail.jsx';
import styles from './SideMenuCard.module.css';

// UI-03 사이드·음료 카드. 수량(1~10)을 고른 뒤 [담기]를 누르면 onAdd(menu, quantity)를 호출한다.
// 품절이면 품절 배지와 비활성 상태로 표시하고 수량·담기 버튼을 숨긴다.
export default function SideMenuCard({ menu, onAdd }) {
  const [quantity, setQuantity] = useState(MIN_QUANTITY);
  const soldout = !menu.available;

  const handleAdd = () => {
    onAdd(menu, quantity);
    setQuantity(MIN_QUANTITY);
  };

  return (
    <Card soldout={soldout}>
      <span className={styles.content}>
        <span className={styles.row}>
          <Thumbnail src={menu.imageUrl} alt={menu.name} dimmed={soldout} />
          <span className={styles.text}>
            <span className={styles.nameRow}>
              <span className={styles.name}>{menu.name}</span>
              {soldout ? <Badge tone="gray">품절</Badge> : null}
            </span>
            {menu.description ? <span className={styles.description}>{menu.description}</span> : null}
            <span className={soldout ? styles.unavailable : styles.price}>
              {soldout ? '선택 불가' : formatPrice(menu.price)}
            </span>
          </span>
        </span>

        {soldout ? null : (
          <span className={styles.controls}>
            <span className={styles.quantity}>
              <button
                type="button"
                className={`${styles.quantityButton} ${styles.minus}`}
                aria-label="수량 줄이기"
                disabled={quantity <= MIN_QUANTITY}
                onClick={() => setQuantity((value) => value - 1)}
              >
                −
              </button>
              <span className={styles.quantityValue}>{quantity}</span>
              <button
                type="button"
                className={`${styles.quantityButton} ${styles.plus}`}
                aria-label="수량 늘리기"
                disabled={quantity >= MAX_QUANTITY}
                onClick={() => setQuantity((value) => value + 1)}
              >
                +
              </button>
            </span>
            <button type="button" className={styles.add} onClick={handleAdd}>
              담기
            </button>
          </span>
        )}
      </span>
    </Card>
  );
}
