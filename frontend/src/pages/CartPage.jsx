import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Stepper from '../components/cart/Stepper.jsx';
import { BackButton, Button, Card, ScreenTitle } from '../components/common/index.js';
import Thumbnail from '../components/menu/Thumbnail.jsx';
import { ITEM_TYPE, ORDER_TYPE, ORDER_TYPE_LABEL } from '../constants/enums.js';
import { ROUTES, customizePath } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import { formatPrice } from '../utils/format.js';
import styles from './CartPage.module.css';

// [전체 비우기]를 한 번 누른 뒤 다시 누르기까지 기다리는 시간
const CLEAR_CONFIRM_MS = 3000;

// 장바구니 카드에 보여줄 재료 요약. 사이드·음료는 구성이 없으므로 보여주지 않는다.
function ingredientSummary(item) {
  if (item.itemType !== ITEM_TYPE.CUSTOM || !item.ingredients) return '';
  return item.ingredients.map((ingredient) => ingredient.name).join(' · ');
}

// UI-06 장바구니 (/cart)
//  - 수량 변경(Stepper), 수정(UI-05 /customize?editItem=), 삭제, 전체 비우기(두 번 눌러 확인), [+ 더 담기](UI-03)
//  - 총 금액은 Σ(단가 × 수량)이며 수량·삭제 시 바로 다시 계산된다.
//  - 비어 있으면 안내와 [메뉴 보러 가기]를 보여주고 [결제하기]를 비활성화한다.
export default function CartPage() {
  const navigate = useNavigate();
  const { orderType, items, totalAmount, changeQuantity, removeItem, clearItems } = useCart();
  const [confirmClear, setConfirmClear] = useState(false);

  useEffect(() => {
    if (!confirmClear) return undefined;
    const timer = setTimeout(() => setConfirmClear(false), CLEAR_CONFIRM_MS);
    return () => clearTimeout(timer);
  }, [confirmClear]);

  const empty = items.length === 0;
  const typeLabel = ORDER_TYPE_LABEL[orderType ?? ORDER_TYPE.DINE_IN];

  const handleClear = () => {
    if (!confirmClear) {
      setConfirmClear(true);
      return;
    }
    clearItems();
    setConfirmClear(false);
  };

  return (
    <div className={styles.root}>
      <BackButton onClick={() => navigate(ROUTES.MENU)} />
      {empty ? null : (
        <button type="button" className={`${styles.clearAll} ${confirmClear ? styles.confirm : ''}`} onClick={handleClear}>
          {confirmClear ? '한 번 더 누르면 비워져요' : '전체 비우기'}
        </button>
      )}

      <ScreenTitle title="장바구니" subtitle={`${typeLabel} 주문 · 메뉴 구성 확인`} />

      <div className={styles.list}>
        {empty ? (
          <div className={styles.empty}>
            <p className={styles.emptyText}>장바구니가 비어 있어요</p>
            <Button variant="secondary" fullWidth onClick={() => navigate(ROUTES.MENU)}>
              메뉴 보러 가기
            </Button>
          </div>
        ) : (
          <>
            {items.map((item) => {
              const summary = ingredientSummary(item);
              return (
                <Card key={item.cartItemId}>
                  <span className={styles.item}>
                    <span className={styles.top}>
                      <Thumbnail src={item.imageUrl} alt={item.itemName} />
                      <span className={styles.info}>
                        <span className={styles.nameRow}>
                          <span className={styles.name}>{item.itemName}</span>
                          <span className={styles.price}>{formatPrice(item.unitPrice * item.quantity)}</span>
                        </span>
                        {summary ? <span className={styles.summary}>{summary}</span> : null}
                      </span>
                    </span>
                    <span className={styles.divider} />
                    <span className={styles.bottom}>
                      <Stepper value={item.quantity} onChange={(next) => changeQuantity(item.cartItemId, next)} />
                      <span className={styles.actions}>
                        {item.itemType === ITEM_TYPE.CUSTOM ? (
                          <button
                            type="button"
                            className={styles.edit}
                            onClick={() => navigate(customizePath({ editItem: item.cartItemId }))}
                          >
                            수정
                          </button>
                        ) : null}
                        <button type="button" className={styles.remove} onClick={() => removeItem(item.cartItemId)}>
                          삭제
                        </button>
                      </span>
                    </span>
                  </span>
                </Card>
              );
            })}
            <button type="button" className={styles.addMore} onClick={() => navigate(ROUTES.MENU)}>
              <span aria-hidden="true">+ </span>더 담기
            </button>
          </>
        )}
      </div>

      <div className={styles.total}>
        <span className={styles.totalLabel}>총 금액</span>
        <span className={styles.totalValue}>{formatPrice(totalAmount)}</span>
      </div>

      <div className={styles.footer}>
        <Button fullWidth disabled={empty} onClick={() => navigate(ROUTES.MEMBERSHIP)}>
          결제하기
        </Button>
      </div>
    </div>
  );
}
