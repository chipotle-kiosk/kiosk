import styles from './Chip.module.css';

// 재료 목록 표시용 알약형 칩. 예: <Chip>현미</Chip>
export default function Chip({ children }) {
  return <span className={styles.root}>{children}</span>;
}
