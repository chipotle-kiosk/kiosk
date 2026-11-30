import styles from './Card.module.css';

// selected: 선택된 카드(연한 빨강 배경 + 빨간 테두리). soldout: 품절(누를 수 없음).
// onClick이 있고 품절이 아니면 <button>, 그 외에는 <div>로 렌더링한다.
// className은 화면에서 배치(여백 등)를 덧붙일 때만 쓴다.
export default function Card({ selected = false, soldout = false, onClick, className = '', children }) {
  const clickable = Boolean(onClick) && !soldout;
  const classes = [
    styles.root,
    selected ? styles.selected : '',
    soldout ? styles.soldout : '',
    clickable ? styles.clickable : '',
    className,
  ]
    .filter(Boolean)
    .join(' ');

  if (clickable) {
    return (
      <button type="button" className={classes} onClick={onClick} aria-pressed={selected}>
        {children}
      </button>
    );
  }
  return (
    <div className={classes} aria-disabled={soldout || undefined}>
      {children}
    </div>
  );
}
