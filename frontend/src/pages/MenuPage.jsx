import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getCombos, getSideMenus } from '../api/index.js';
import { BackButton, Button, ScreenTitle } from '../components/common/index.js';
import CartBar from '../components/menu/CartBar.jsx';
import ComboCard from '../components/menu/ComboCard.jsx';
import CustomBanner from '../components/menu/CustomBanner.jsx';
import SideMenuCard from '../components/menu/SideMenuCard.jsx';
import Tabs from '../components/menu/Tabs.jsx';
import { ITEM_TYPE, ORDER_TYPE } from '../constants/enums.js';
import { ROUTES, comboDetailPath, customizePath } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import useLoad from '../hooks/useLoad.js';
import styles from './MenuPage.module.css';

const TAB_COMBOS = 'combos';
const TAB_CUSTOM = 'custom';
const TAB_SIDES = 'sides';

const TABS = [
  { key: TAB_COMBOS, label: '추천 조합' },
  { key: TAB_CUSTOM, label: '직접 만들기' },
  { key: TAB_SIDES, label: '사이드·음료' },
];

// UI-03 메뉴 목록 (/menu)
//  - 추천 조합 탭: [+ 직접 만들기] 배너(→ UI-05), 추천 조합 카드(→ UI-04)
//  - 직접 만들기 탭: 누르면 UI-05 빈 선택 상태로 이동
//  - 사이드·음료 탭: 수량을 고른 뒤 담기
//  - 하단 장바구니 바(→ UI-06)는 담긴 항목이 있을 때만 보인다
export default function MenuPage() {
  const navigate = useNavigate();
  const { orderType, totalQuantity, totalAmount, addItem } = useCart();

  const [activeTab, setActiveTab] = useState(TAB_COMBOS);
  const [sidesVisited, setSidesVisited] = useState(false);

  const [combosState, reloadCombos] = useLoad(getCombos, true);
  const [sidesState, reloadSides] = useLoad(getSideMenus, sidesVisited);

  const orderLabel =
    orderType === ORDER_TYPE.DINE_IN ? '매장 주문' : orderType === ORDER_TYPE.TAKEOUT ? '포장 주문' : '';

  const goCustomize = () => navigate(customizePath());

  const handleTabChange = (key) => {
    if (key === TAB_CUSTOM) {
      goCustomize();
      return;
    }
    if (key === TAB_SIDES) setSidesVisited(true);
    setActiveTab(key);
  };

  const handleAddSide = (menu, quantity) => {
    addItem({
      itemType: ITEM_TYPE.SIDE,
      itemName: menu.name,
      quantity,
      unitPrice: menu.price,
      sideMenuId: menu.sideMenuId,
      imageUrl: menu.imageUrl,
    });
  };

  // 불러오는 중, 오류(다시 불러오기 버튼), 목록 표시를 한곳에서 처리한다.
  const renderList = (state, reload, renderItems) => {
    if (state.status === 'loading') {
      return <p className={styles.message}>불러오는 중이에요</p>;
    }
    if (state.status === 'error') {
      return (
        <>
          <p className={styles.message}>메뉴를 불러오지 못했어요. 다시 불러와 주세요.</p>
          <Button variant="secondary" fullWidth onClick={reload}>
            다시 불러오기
          </Button>
        </>
      );
    }
    return renderItems(state.data);
  };

  return (
    <div className={styles.root}>
      <BackButton onClick={() => navigate(ROUTES.ORDER_TYPE)} />
      {orderLabel ? <span className={styles.orderLabel}>{orderLabel}</span> : null}

      <ScreenTitle title="메뉴를 골라주세요" />

      <div className={styles.tabs}>
        <Tabs tabs={TABS} activeKey={activeTab} onChange={handleTabChange} />
      </div>

      <div className={styles.list}>
        {activeTab === TAB_COMBOS ? (
          <>
            <CustomBanner onClick={goCustomize} />
            {renderList(combosState, reloadCombos, ({ combos }) => (
              <>
                {combos.map((combo) => (
                  <ComboCard
                    key={combo.comboId}
                    combo={combo}
                    onClick={() => navigate(comboDetailPath(combo.comboId))}
                  />
                ))}
                <p className={styles.note}>사이드·음료 탭에서 추가 주문</p>
              </>
            ))}
          </>
        ) : null}

        {activeTab === TAB_SIDES
          ? renderList(sidesState, reloadSides, ({ sideMenus }) =>
              sideMenus.map((menu) => <SideMenuCard key={menu.sideMenuId} menu={menu} onAdd={handleAddSide} />),
            )
          : null}
      </div>

      {totalQuantity > 0 ? (
        <CartBar count={totalQuantity} total={totalAmount} onClick={() => navigate(ROUTES.CART)} />
      ) : null}
    </div>
  );
}
