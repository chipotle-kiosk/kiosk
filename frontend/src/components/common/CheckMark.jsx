import styles from './CheckMark.module.css';

// shape: 'square'(재료 선택, UI-05) | 'circle'(결제 수단 선택, UI-08). 표시용이라 클릭은 감싸는 Card가 받는다.
export default function CheckMark({ checked = false, shape = 'square' }) {
  const classes = [styles.root, shape === 'circle' ? styles.circle : styles.square, checked ? styles.checked : '']
    .filter(Boolean)
    .join(' ');

  return (
    <span className={classes} aria-hidden="true">
      {checked ? (
        <svg
          className={styles.icon}
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="3"
          strokeLinecap="round"
          strokeLinejoin="round"
        >
          <path d="M6 12.5 L10.5 17 L18 8" />
        </svg>
      ) : null}
    </span>
  );
}
