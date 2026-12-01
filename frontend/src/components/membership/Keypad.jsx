import { BackspaceIcon } from '../common/index.js';
import styles from './Keypad.module.css';

const DIGITS = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];

// UI-07 숫자 키패드. 3열 x 4행, 맨 아래 줄은 왼쪽 비움 · 0 · 지우기(베이지).
// 숫자 키를 누르면 onDigit('1'~'9', '0'), 지우기 키를 누르면 onDelete()를 호출한다.
export default function Keypad({ onDigit, onDelete }) {
  return (
    <div className={styles.root}>
      {DIGITS.map((digit) => (
        <button key={digit} type="button" className={styles.key} onClick={() => onDigit(digit)}>
          {digit}
        </button>
      ))}
      <span aria-hidden="true" />
      <button type="button" className={styles.key} onClick={() => onDigit('0')}>
        0
      </button>
      <button type="button" className={`${styles.key} ${styles.delete}`} aria-label="지우기" onClick={onDelete}>
        <BackspaceIcon />
      </button>
    </div>
  );
}
