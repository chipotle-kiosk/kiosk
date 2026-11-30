import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { IDLE_TIMEOUT_MS } from '../constants/enums.js';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';

const INPUT_EVENTS = ['pointerdown', 'touchstart', 'click', 'keydown'];

// timeoutMs(기본 120초) 동안 입력(터치, 클릭, 키 입력)이 없으면 장바구니·회원 정보를 초기화하고 /로 이동한다.
export default function useIdleReset({ enabled = true, timeoutMs = IDLE_TIMEOUT_MS } = {}) {
  const { reset } = useCart();
  const navigate = useNavigate();

  // 타이머 콜백이 항상 최신 reset, navigate를 쓰도록 ref에 보관한다.
  const latest = useRef({ reset, navigate });
  useEffect(() => {
    latest.current = { reset, navigate };
  });

  useEffect(() => {
    if (!enabled) return undefined;

    let timer;
    const arm = () => {
      clearTimeout(timer);
      timer = setTimeout(() => {
        latest.current.reset();
        latest.current.navigate(ROUTES.START, { replace: true });
      }, timeoutMs);
    };

    arm();
    INPUT_EVENTS.forEach((name) => window.addEventListener(name, arm, { capture: true, passive: true }));

    return () => {
      clearTimeout(timer);
      INPUT_EVENTS.forEach((name) => window.removeEventListener(name, arm, { capture: true }));
    };
  }, [enabled, timeoutMs]);
}
