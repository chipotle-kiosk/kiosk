import styles from './Button.module.css';

// variant: 'primary'(빨강) | 'secondary'(베이지). disabled이면 베이지 바탕에 흐린 글자.
// fullWidth: 전체 폭. 두 개를 나란히 놓을 때는 <ButtonRow>로 감싼다.
export default function Button({
  variant = 'primary',
  disabled = false,
  fullWidth = false,
  onClick,
  type = 'button',
  children,
}) {
  const classes = [styles.root, variant === 'secondary' ? styles.secondary : styles.primary, fullWidth ? styles.fullWidth : '']
    .filter(Boolean)
    .join(' ');

  return (
    <button type={type} className={classes} disabled={disabled} onClick={onClick}>
      {children}
    </button>
  );
}

// 보조(secondary) 1 : 주(primary) 1.3 비율로 두 버튼을 나란히 놓는다. 예:
//   <ButtonRow><Button variant="secondary">이전</Button><Button>다음</Button></ButtonRow>
export function ButtonRow({ children }) {
  return <div className={styles.row}>{children}</div>;
}
