import { useLocation } from 'react-router-dom';
import { ROUTES } from '../constants/routes.js';
import useIdleReset from '../hooks/useIdleReset.js';

// 120초 무입력 초기화를 적용한다. 직원 화면(/staff)에는 적용하지 않는다.
export default function IdleResetGate() {
  const { pathname } = useLocation();
  const isStaff = pathname === ROUTES.STAFF || pathname.startsWith(`${ROUTES.STAFF}/`);

  useIdleReset({ enabled: !isStaff });

  return null;
}
