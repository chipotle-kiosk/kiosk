import styles from './BackButton.module.css';

// 캔버스 왼쪽 위에 스스로 자리 잡는다(position: absolute). 예: <BackButton onClick={() => navigate(-1)} />
export default function BackButton({ onClick, ariaLabel = '뒤로' }) {
  return (
    <button type="button" className={styles.root} onClick={onClick} aria-label={ariaLabel}>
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
        <path d="M15 4 L7 12 L15 20" />
      </svg>
    </button>
  );
}
