import styles from './Tabs.module.css';

// UI-03 탭. tabs=[{ key, label }], activeKey: 활성 탭의 key, onChange(key)
export default function Tabs({ tabs, activeKey, onChange }) {
  return (
    <div className={styles.root} role="tablist">
      {tabs.map((tab) => {
        const active = tab.key === activeKey;
        return (
          <button
            key={tab.key}
            type="button"
            role="tab"
            aria-selected={active}
            className={`${styles.tab} ${active ? styles.active : ''}`}
            onClick={() => onChange?.(tab.key)}
          >
            {tab.label}
          </button>
        );
      })}
    </div>
  );
}
