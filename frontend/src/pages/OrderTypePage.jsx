import { useNavigate } from 'react-router-dom';
import {
  BackButton,
  Button,
  ButtonRow,
  Card,
  DineInIcon,
  ScreenTitle,
  TakeoutIcon,
} from '../components/common/index.js';
import { ORDER_TYPE } from '../constants/enums.js';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import styles from './OrderTypePage.module.css';

const OPTIONS = [
  { type: ORDER_TYPE.DINE_IN, Icon: DineInIcon, title: '매장', description: '매장에서 식사해요' },
  { type: ORDER_TYPE.TAKEOUT, Icon: TakeoutIcon, title: '포장', description: '가지고 갈게요' },
];

// UI-02 주문 유형 선택 (/order-type)
// 유형을 고르지 않으면 [다음]이 비활성화된다. 선택한 유형은 CartContext의 orderType에 보관된다.
export default function OrderTypePage() {
  const navigate = useNavigate();
  const { orderType, setOrderType } = useCart();

  const goBack = () => navigate(ROUTES.START);

  return (
    <div className={styles.root}>
      <BackButton onClick={goBack} />

      <div className={styles.header}>
        <ScreenTitle title="어디서 드시나요?" subtitle="주문 유형을 선택해 주세요" />
      </div>

      <div className={styles.options}>
        {OPTIONS.map(({ type, Icon, title, description }) => (
          <Card
            key={type}
            className={styles.card}
            selected={orderType === type}
            onClick={() => setOrderType(type)}
          >
            <span className={styles.option}>
              <span className={styles.icon} aria-hidden="true">
                <Icon />
              </span>
              <span className={styles.text}>
                <span className={styles.optionTitle}>{title}</span>
                <span className={styles.optionDescription}>{description}</span>
              </span>
            </span>
          </Card>
        ))}
      </div>

      <div className={styles.footer}>
        <ButtonRow>
          <Button variant="secondary" onClick={goBack}>
            뒤로
          </Button>
          <Button disabled={!orderType} onClick={() => navigate(ROUTES.MENU)}>
            다음
          </Button>
        </ButtonRow>
      </div>
    </div>
  );
}
