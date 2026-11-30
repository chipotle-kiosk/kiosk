import styles from './StepProgress.module.css';

// UI-05 단계 표시. current: 현재 단계(1부터), total: 전체 단계(기본 6), label: 단계 이름(예: '프로틴'), required: 필수 단계 여부.
// 완료·현재 단계 막대는 빨강, 이후 단계는 베이지.
export default function StepProgress({ current, total = 6, label, required = false }) {
  const steps = Array.from({ length: total }, (_, index) => index + 1);

  return (
    <div className={styles.root}>
      <div className={styles.meta}>
        <span className={styles.pill}>
          {current} / {total} {label}
        </span>
        {required ? <span className={styles.required}>필수</span> : null}
      </div>
      <div
        className={styles.bars}
        role="progressbar"
        aria-valuemin={1}
        aria-valuemax={total}
        aria-valuenow={current}
      >
        {steps.map((step) => (
          <span key={step} className={`${styles.bar} ${step <= current ? styles.done : ''}`} />
        ))}
      </div>
    </div>
  );
}
