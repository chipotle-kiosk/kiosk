import { MIN_QUANTITY, STEPPER_MAX_QUANTITY } from '../../constants/enums.js';
import { MinusIcon, PlusIcon } from '../common/index.js';
import styles from './Stepper.module.css';

// UI-06 수량 선택. 베이지 알약 안에 [−](흰 원) 숫자 [+](빨간 원).
// value가 min이면 [−], max이면 [+]가 비활성화된다. 값이 바뀌면 onChange(다음 값)을 호출한다.
export default function Stepper({ value, onChange, min = MIN_QUANTITY, max = STEPPER_MAX_QUANTITY }) {
  return (
    <span className={styles.root}>
      <button
        type="button"
        className={`${styles.button} ${styles.minus}`}
        aria-label="수량 줄이기"
        disabled={value <= min}
        onClick={() => onChange(value - 1)}
      >
        <MinusIcon />
      </button>
      <span className={styles.value} aria-live="polite">
        {value}
      </span>
      <button
        type="button"
        className={`${styles.button} ${styles.plus}`}
        aria-label="수량 늘리기"
        disabled={value >= max}
        onClick={() => onChange(value + 1)}
      >
        <PlusIcon />
      </button>
    </span>
  );
}
