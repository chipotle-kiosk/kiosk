import styles from './ScreenTitle.module.css';

// 화면 제목 + 선택 부제. 예: <ScreenTitle title="어디서 드시나요?" subtitle="주문 유형을 선택해 주세요" />
export default function ScreenTitle({ title, subtitle }) {
  return (
    <div className={styles.root}>
      <h1 className={styles.title}>{title}</h1>
      {subtitle ? <p className={styles.subtitle}>{subtitle}</p> : null}
    </div>
  );
}
