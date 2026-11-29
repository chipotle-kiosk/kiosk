import { useState } from 'react';
import styles from './Thumbnail.module.css';

// 카드 안 정사각형 사진. 이미지가 없거나(null) 불러오지 못하면 --color-beige-soft 박스로 대체한다.
// dimmed: 품절 카드에서 사진을 흐리게 표시한다.
export default function Thumbnail({ src, alt = '', dimmed = false }) {
  const [failedSrc, setFailedSrc] = useState(null);
  const classes = [styles.root, dimmed ? styles.dimmed : ''].filter(Boolean).join(' ');

  if (src && failedSrc !== src) {
    return <img className={classes} src={src} alt={alt} onError={() => setFailedSrc(src)} />;
  }
  return <span className={classes} aria-hidden="true" />;
}
