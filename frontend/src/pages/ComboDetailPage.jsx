import { useCallback, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { getComboDetail, validateCustom } from '../api/index.js';
import { BackButton, Button, ButtonRow, Card, Chip, ScreenTitle } from '../components/common/index.js';
import { ITEM_TYPE } from '../constants/enums.js';
import { ROUTES, customizePath } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import useLoad from '../hooks/useLoad.js';
import { formatPrice } from '../utils/format.js';
import styles from './ComboDetailPage.module.css';

// UI-04 추천 조합 상세 (/combo/:comboId)
//  - [바로 담기]: 서버가 구성을 검증(GET /api/menu/custom/validate)한 뒤 장바구니에 담고 UI-06으로 이동
//  - [재료 변경]: 추천 재료가 미리 선택된 UI-05(/customize?comboId=)로 이동
//  - 구성에 품절 재료가 있으면 [바로 담기]를 막고 안내한다.
export default function ComboDetailPage() {
  const navigate = useNavigate();
  const { comboId } = useParams();
  const { addItem } = useCart();

  const load = useCallback(() => getComboDetail(comboId), [comboId]);
  const [state, reload] = useLoad(load);
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState('');
  const [failedImage, setFailedImage] = useState(null); // 불러오지 못한 사진 주소. 같으면 베이지 자리표시를 보여준다

  const combo = state.status === 'ready' ? state.data : null;
  // 화면에 보여주는 구성은 형태(볼·부리또 등)를 뺀 재료다. 이름에 이미 형태가 들어 있다.
  const shown = combo ? combo.ingredients.filter((ingredient) => ingredient.stepOrder !== 1) : [];

  const handleAdd = async () => {
    setAdding(true);
    setMessage('');
    try {
      const ingredientIds = combo.ingredients.map((ingredient) => ingredient.ingredientId);
      const result = await validateCustom(ingredientIds);
      if (!result.valid) {
        setMessage(result.violations.map((violation) => violation.message).join(' '));
        return;
      }
      addItem({
        itemType: ITEM_TYPE.CUSTOM,
        itemName: result.itemName,
        quantity: 1,
        unitPrice: result.price,
        ingredientIds,
        ingredients: result.items,
        sourceComboId: combo.comboId,
        imageUrl: combo.imageUrl,
      });
      navigate(ROUTES.CART);
    } catch (error) {
      setMessage(error?.message || '담지 못했어요. 다시 시도해 주세요.');
    } finally {
      setAdding(false);
    }
  };

  const renderBody = () => {
    if (state.status === 'loading') {
      return <p className={styles.status}>불러오는 중이에요</p>;
    }
    if (state.status === 'error') {
      return (
        <>
          <p className={styles.status}>추천 조합을 불러오지 못했어요. 다시 불러와 주세요.</p>
          <Button variant="secondary" fullWidth onClick={reload}>
            다시 불러오기
          </Button>
        </>
      );
    }
    return (
      <>
        <ScreenTitle title={combo.name} subtitle={shown.map((ingredient) => ingredient.name).join(' · ')} />
        <p className={styles.price}>{formatPrice(combo.price)}</p>

        <Card className={styles.info}>
          <div className={styles.infoInner}>
            <p className={styles.infoLabel}>기본 구성</p>
            <div className={styles.chips}>
              {shown.map((ingredient) => (
                <Chip key={ingredient.ingredientId}>{ingredient.name}</Chip>
              ))}
            </div>
          </div>
        </Card>

        {combo.available ? null : (
          <p className={styles.notice}>품절된 재료가 있어요. 재료를 변경하거나 다른 메뉴를 선택해 주세요.</p>
        )}
        {message ? <p className={styles.error}>{message}</p> : null}
      </>
    );
  };

  return (
    <div className={styles.root}>
      <div className={styles.hero}>
        {combo?.imageUrl && failedImage !== combo.imageUrl ? (
          <img
            className={styles.heroImage}
            src={combo.imageUrl}
            alt={combo.name}
            onError={() => setFailedImage(combo.imageUrl)}
          />
        ) : null}
      </div>
      <BackButton onClick={() => navigate(ROUTES.MENU)} />
      <span className={styles.heroBadge}>추천 조합</span>

      <div className={styles.body}>{renderBody()}</div>

      <div className={styles.footer}>
        <ButtonRow>
          <Button variant="secondary" onClick={() => navigate(customizePath({ comboId }))}>
            재료 변경
          </Button>
          <Button disabled={!combo || !combo.available || adding} onClick={handleAdd}>
            바로 담기
          </Button>
        </ButtonRow>
      </div>
    </div>
  );
}
