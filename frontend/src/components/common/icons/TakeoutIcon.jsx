import styles from './Icon.module.css';

// 포장 아이콘(paper-bag). Lucide 아이콘(ISC 라이선스)의 경로를 직접 옮겨 담았다.
// 선 두께는 일정하고 색은 currentColor, 크기는 부모의 font-size(1em)를 따른다.
export default function TakeoutIcon({ className = '' }) {
  return (
    <svg
      className={`${styles.icon} ${className}`.trim()}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.25"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path d="M5.364 3.848C4 6 3 9.652 3 12.652V19a2 2 0 002 2h14a2 2 0 002-2v-5c0-2.334-1.816-4.668-2.622-7.002" />
      <path d="M7 3h11.379a2 2 0 011.789 1.106l.723 1.447A1 1 0 0119.997 7h-8.525a2 2 0 01-1.789-1.106L8.79 4.105a2 2 0 10-3.579 1.789l2.261 4.522A5 5 0 018 12.652V21" />
    </svg>
  );
}
