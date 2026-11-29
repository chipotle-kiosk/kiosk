import { formatPrice } from '../../utils/format.js';
import { Badge, Card, CheckMark } from '../common/index.js';
import styles from './MaterialCard.module.css';

// UI-05 재료 카드. ingredient는 GET /api/menu/ingredient-groups 의 재료({ ingredientId, name, price, available }).
// hint: 이름 아래 안내(예: '1개 선택'). 품절이면 품절 배지와 비활성 상태로 표시하고 누를 수 없다.
// 가격이 있는 재료(프로틴 등)만 오른쪽에 '+12,800원'으로 표시하고, 0원이면 가격을 숨긴다.
export default function MaterialCard({ ingredient, hint, selected, onToggle }) {
  const soldout = !ingredient.available;

  return (
    <Card className={styles.card} selected={selected} soldout={soldout} onClick={onToggle}>
      <span className={styles.row}>
        <CheckMark checked={selected} />
        <span className={styles.text}>
          <span className={styles.nameRow}>
            <span className={styles.name}>{ingredient.name}</span>
            {soldout ? <Badge tone="gray">품절</Badge> : null}
          </span>
          <span className={styles.hint}>{hint}</span>
        </span>
        {ingredient.price > 0 ? <span className={styles.price}>+{formatPrice(ingredient.price)}</span> : null}
      </span>
    </Card>
  );
}
