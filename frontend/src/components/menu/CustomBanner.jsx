import styles from './CustomBanner.module.css';

// UI-03 추천 조합 목록 위의 [+ 직접 만들기] 배너. 누르면 onClick (UI-05 빈 선택 상태로 이동).
export default function CustomBanner({ onClick }) {
  return (
    <button type="button" className={styles.root} onClick={onClick}>
      <span className={styles.label}>
        <svg
          className={styles.plus}
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="3"
          strokeLinecap="round"
          aria-hidden="true"
        >
          <path d="M12 3 V21 M3 12 H21" />
        </svg>
        직접 만들기
      </span>
      <svg
        className={styles.icon}
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="3"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <path d="M9 4 L17 12 L9 20" />
      </svg>
    </button>
  );
}
