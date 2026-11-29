import { Navigate, Outlet, Route, Routes } from 'react-router-dom';
import IdleResetGate from './components/IdleResetGate.jsx';
import KioskFrame from './components/KioskFrame.jsx';
import { ROUTES } from './constants/routes.js';
import CartPage from './pages/CartPage.jsx';
import ComboDetailPage from './pages/ComboDetailPage.jsx';
import CompletePage from './pages/CompletePage.jsx';
import CustomizePage from './pages/CustomizePage.jsx';
import MembershipPage from './pages/MembershipPage.jsx';
import MenuPage from './pages/MenuPage.jsx';
import OrderStartPage from './pages/OrderStartPage.jsx';
import OrderTypePage from './pages/OrderTypePage.jsx';
import PaymentPage from './pages/PaymentPage.jsx';
import StaffPage from './pages/StaffPage.jsx';

// 고객 화면(UI-01~09)은 1080x1920 KioskFrame 안에서 렌더링한다.
function KioskLayout() {
  return (
    <KioskFrame>
      <Outlet />
    </KioskFrame>
  );
}

// 모든 라우트를 여기에 미리 등록한다. 이후 화면 개발 중에는 이 파일을 수정하지 않는다.
export default function App() {
  return (
    <>
      <IdleResetGate />
      <Routes>
        <Route element={<KioskLayout />}>
          <Route path={ROUTES.START} element={<OrderStartPage />} />
          <Route path={ROUTES.ORDER_TYPE} element={<OrderTypePage />} />
          <Route path={ROUTES.MENU} element={<MenuPage />} />
          <Route path={ROUTES.COMBO_DETAIL} element={<ComboDetailPage />} />
          <Route path={ROUTES.CUSTOMIZE} element={<CustomizePage />} />
          <Route path={ROUTES.CART} element={<CartPage />} />
          <Route path={ROUTES.MEMBERSHIP} element={<MembershipPage />} />
          <Route path={ROUTES.PAYMENT} element={<PaymentPage />} />
          <Route path={ROUTES.COMPLETE} element={<CompletePage />} />
        </Route>
        {/* 직원 화면(UI-10)은 KioskFrame 밖에서 전체 화면으로 렌더링한다. */}
        <Route path={ROUTES.STAFF} element={<StaffPage />} />
        <Route path="*" element={<Navigate to={ROUTES.START} replace />} />
      </Routes>
    </>
  );
}
