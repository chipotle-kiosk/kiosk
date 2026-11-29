import { formatPrice } from '../../utils/format.js';
import { Badge, Card } from '../common/index.js';
import Thumbnail from './Thumbnail.jsx';
import styles from './ComboCard.module.css';

// 카드에 보여줄 재료 요약. 형태는 빼고 프로틴을 맨 앞에, 나머지는 단계 순서대로 둔다.
function summarize(ingredients) {
  const withoutForm = ingredients.filter((ingredient) => ingredient.stepOrder !== 1);
  const protein = withoutForm.filter((ingredient) => ingredient.stepOrder === 4);
  const others = withoutForm.filter((ingredient) => ingredient.stepOrder !== 4);
  return [...protein, ...others].map((ingredient) => ingredient.name).join(' · ');
}

// UI-03 추천 조합 카드. combo는 GET /api/menu/combos 의 항목이다.
// 품절(available=false)이면 품절 배지와 비활성 상태로 표시하고 누를 수 없다.
export default function ComboCard({ combo, onClick }) {
  const soldout = !combo.available;
  const rank = String(combo.displayRank).padStart(2, '0');

  return (
    <Card soldout={soldout} onClick={onClick}>
      <span className={styles.row}>
        <Thumbnail src={combo.imageUrl} alt={combo.name} dimmed={soldout} />
        <span className={styles.text}>
          <span className={styles.nameRow}>
            <span className={styles.name}>
              {rank} {combo.name}
            </span>
            {soldout ? <Badge tone="gray">품절</Badge> : null}
          </span>
          <span className={styles.summary}>{soldout ? '현재 선택할 수 없어요' : summarize(combo.ingredients)}</span>
        </span>
        <span className={soldout ? styles.unavailable : styles.price}>
          {soldout ? '선택 불가' : formatPrice(combo.price)}
        </span>
      </span>
    </Card>
  );
}
