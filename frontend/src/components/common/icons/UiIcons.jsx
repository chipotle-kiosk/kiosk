import styles from './Icon.module.css';

// 화면 안에서 쓰는 작은 선 아이콘들. Lucide 아이콘(ISC 라이선스)의 경로를 직접 옮겨 담았다(패키지 설치 없음).
// 색은 currentColor, 크기는 부모의 font-size(1em)를 따른다.
function LineIcon({ className = '', strokeWidth = 2.25, children }) {
  return (
    <svg
      className={`${styles.icon} ${className}`.trim()}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={strokeWidth}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {children}
    </svg>
  );
}

// credit-card
export function CreditCardIcon(props) {
  return (
    <LineIcon {...props}>
      <rect width="20" height="14" x="2" y="5" rx="2" />
      <line x1="2" x2="22" y1="10" y2="10" />
    </LineIcon>
  );
}

// smartphone
export function SmartphoneIcon(props) {
  return (
    <LineIcon {...props}>
      <rect width="14" height="20" x="5" y="2" rx="2" ry="2" />
      <path d="M12 18h.01" />
    </LineIcon>
  );
}

// circle-alert (느낌표가 있는 원)
export function CircleAlertIcon(props) {
  return (
    <LineIcon {...props}>
      <circle cx="12" cy="12" r="10" />
      <line x1="12" x2="12" y1="8" y2="12" />
      <line x1="12" x2="12.01" y1="16" y2="16" />
    </LineIcon>
  );
}

// refresh-cw (새로고침)
export function RefreshIcon(props) {
  return (
    <LineIcon {...props}>
      <path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8" />
      <path d="M21 3v5h-5" />
      <path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16" />
      <path d="M8 16H3v5" />
    </LineIcon>
  );
}

// delete (백스페이스)
export function BackspaceIcon(props) {
  return (
    <LineIcon {...props}>
      <path d="M10 5a2 2 0 0 0-1.344.519l-6.328 5.74a1 1 0 0 0 0 1.481l6.328 5.741A2 2 0 0 0 10 19h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2z" />
      <path d="m12 9 6 6" />
      <path d="m18 9-6 6" />
    </LineIcon>
  );
}

// plus
export function PlusIcon(props) {
  return (
    <LineIcon {...props}>
      <path d="M5 12h14" />
      <path d="M12 5v14" />
    </LineIcon>
  );
}

// minus
export function MinusIcon(props) {
  return (
    <LineIcon {...props}>
      <path d="M5 12h14" />
    </LineIcon>
  );
}

// check
export function CheckIcon(props) {
  return (
    <LineIcon {...props}>
      <path d="M20 6 9 17l-5-5" />
    </LineIcon>
  );
}
