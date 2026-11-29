import styles from './Badge.module.css';

// tone: 'red'(결제완료·추천 조합) | 'amber'(조리중) | 'green'(준비완료) | 'gray'(품절)
export default function Badge({ tone = 'red', children }) {
  const toneClass = styles[tone] ?? styles.red;
  return <span className={`${styles.root} ${toneClass}`}>{children}</span>;
}
