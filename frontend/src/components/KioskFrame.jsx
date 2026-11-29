import { useEffect, useState } from 'react';
import { KIOSK_HEIGHT, KIOSK_WIDTH } from '../constants/enums.js';

// 브라우저 창 크기에 맞춰 비율을 유지한 채 축소한다. 최대 배율은 1이다(확대하지 않음).
function computeScale() {
  return Math.min(window.innerWidth / KIOSK_WIDTH, window.innerHeight / KIOSK_HEIGHT, 1);
}

// 1080x1920 고정 캔버스. 자식 화면은 이 좌표계(1080x1920) 기준으로 작성한다.
// 캔버스 배경은 --color-bg, 캔버스 바깥(양옆·위아래)은 --color-stage, 가장자리 그림자는 --shadow-frame.
// 직원 화면(/staff)은 이 프레임을 쓰지 않는다.
export default function KioskFrame({ children }) {
  const [scale, setScale] = useState(computeScale);

  useEffect(() => {
    const onResize = () => setScale(computeScale());
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  return (
    <div style={{ position: 'fixed', inset: 0, overflow: 'hidden', background: 'var(--color-stage)' }}>
      <div
        style={{
          position: 'absolute',
          left: '50%',
          top: '50%',
          width: KIOSK_WIDTH,
          height: KIOSK_HEIGHT,
          overflow: 'hidden',
          background: 'var(--color-bg)',
          boxShadow: 'var(--shadow-frame)',
          transform: `translate(-50%, -50%) scale(${scale})`,
          transformOrigin: 'center center',
        }}
      >
        {children}
      </div>
    </div>
  );
}
