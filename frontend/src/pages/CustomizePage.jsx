import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { getComboDetail, getIngredientGroups, validateCustom } from '../api/index.js';
import { BackButton, Button, ButtonRow, ScreenTitle } from '../components/common/index.js';
import MaterialCard from '../components/customize/MaterialCard.jsx';
import StepProgress from '../components/customize/StepProgress.jsx';
import { ITEM_TYPE } from '../constants/enums.js';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import useLoad from '../hooks/useLoad.js';
import { formatPrice } from '../utils/format.js';
import styles from './CustomizePage.module.css';

const DEFAULT_STEP_NAMES = '형태 → 밥 → 콩 → 프로틴 → 살사 → 토핑';

const loadGroups = () => getIngredientGroups();

// 카드 아래 안내 문구. 예: '1개 선택', '최대 2개 선택', '1~2개 선택'
function hintText(group) {
  if (group.minSelect === group.maxSelect) return `${group.maxSelect}개 선택`;
  if (group.minSelect === 0) return `최대 ${group.maxSelect}개 선택`;
  return `${group.minSelect}~${group.maxSelect}개 선택`;
}

// 최소 개수를 채우지 못했을 때 보여주는 문구
function minMessage(group) {
  return group.minSelect === group.maxSelect
    ? `${group.name}은(는) ${group.minSelect}개를 선택해 주세요.`
    : `${group.name}은(는) 최소 ${group.minSelect}개를 선택해 주세요.`;
}

// UI-05 재료 선택 (/customize)
//   /customize                    빈 상태 (UI-03의 [직접 만들기])
//   /customize?comboId=1          추천 재료 미리 선택 (UI-04의 [재료 변경])
//   /customize?editItem=<id>      장바구니 항목 수정 (UI-06의 [수정]). 저장은 updateItem으로 기존 항목을 갱신한다.
// 6단계(형태→밥→콩→프로틴→살사→토핑)를 한 화면 틀에서 차례로 고른다. 선택 중 가격은 받아 둔 재료 가격으로 즉시 계산하고,
// 마지막 단계의 [담기]에서 서버(GET /api/menu/custom/validate)가 검증하고 가격과 메뉴명을 확정한다.
export default function CustomizePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const comboId = searchParams.get('comboId');
  const editItemId = searchParams.get('editItem');
  const { items, addItem, updateItem } = useCart();

  const editItem = useMemo(
    () => (editItemId ? items.find((item) => item.cartItemId === editItemId && item.itemType === ITEM_TYPE.CUSTOM) ?? null : null),
    [items, editItemId],
  );
  const wantCombo = Boolean(comboId) && !editItemId;

  const [groupsState, reloadGroups] = useLoad(loadGroups);
  const loadCombo = useCallback(() => getComboDetail(comboId), [comboId]);
  const [comboState] = useLoad(loadCombo, wantCombo);

  const [selected, setSelected] = useState(null); // 선택한 재료 ID 목록. null이면 아직 초기화 전
  const [step, setStep] = useState(0);
  const [notice, setNotice] = useState('');
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const listRef = useRef(null);

  const groups = groupsState.status === 'ready' ? groupsState.data.groups : null;

  // 처음 한 번, 재료 목록(과 추천 조합)이 준비되면 선택 상태를 만든다. 품절 재료는 제외한다.
  useEffect(() => {
    if (selected !== null || !groups) return;
    if (wantCombo && comboState.status === 'loading') return;

    let wanted = [];
    if (editItemId) wanted = editItem?.ingredientIds ?? [];
    else if (wantCombo && comboState.status === 'ready') wanted = comboState.data.ingredients.map((i) => i.ingredientId);

    const available = new Set(groups.flatMap((g) => g.ingredients.filter((i) => i.available).map((i) => i.ingredientId)));
    const initial = wanted.filter((id) => available.has(id));
    setSelected(initial);
    if (initial.length < wanted.length) setNotice('품절된 재료는 선택에서 제외했어요.');
  }, [selected, groups, wantCombo, comboState, editItemId, editItem]);

  // 단계가 바뀌면 목록을 맨 위로 되돌린다.
  useEffect(() => {
    listRef.current?.scrollTo?.({ top: 0 });
  }, [step]);

  const goBack = () => (window.history.length > 1 ? navigate(-1) : navigate(ROUTES.MENU));

  const renderStatus = () => {
    if (groupsState.status === 'error') {
      return (
        <>
          <p className={styles.status}>재료를 불러오지 못했어요. 다시 불러와 주세요.</p>
          <Button variant="secondary" fullWidth onClick={reloadGroups}>
            다시 불러오기
          </Button>
        </>
      );
    }
    return <p className={styles.status}>불러오는 중이에요</p>;
  };

  if (!groups || selected === null) {
    return (
      <div className={styles.root}>
        <BackButton onClick={goBack} />
        <span className={styles.steps}>{DEFAULT_STEP_NAMES}</span>
        <ScreenTitle title="재료를 골라주세요" />
        {renderStatus()}
      </div>
    );
  }

  const selectedSet = new Set(selected);
  const group = groups[step];
  const inGroup = group.ingredients.filter((ingredient) => selectedSet.has(ingredient.ingredientId));
  const count = inGroup.length;
  const isLast = step === groups.length - 1;
  const minError = count < group.minSelect ? minMessage(group) : '';
  const total = groups
    .flatMap((g) => g.ingredients)
    .filter((ingredient) => selectedSet.has(ingredient.ingredientId))
    .reduce((sum, ingredient) => sum + ingredient.price, 0);

  const handleToggle = (ingredient) => {
    setMessage('');
    setNotice('');
    const id = ingredient.ingredientId;
    if (selectedSet.has(id)) {
      setSelected(selected.filter((selectedId) => selectedId !== id));
      return;
    }
    if (count >= group.maxSelect) {
      if (group.maxSelect === 1) {
        // 1개만 고르는 단계에서는 다른 재료를 누르면 선택이 바뀐다.
        const replaced = new Set(inGroup.map((i) => i.ingredientId));
        setSelected([...selected.filter((selectedId) => !replaced.has(selectedId)), id]);
      } else {
        setMessage(`${group.name}은(는) 최대 ${group.maxSelect}개까지 선택할 수 있어요.`);
      }
      return;
    }
    setSelected([...selected, id]);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setMessage('');
    try {
      const orderedIds = groups.flatMap((g) =>
        g.ingredients.filter((ingredient) => selectedSet.has(ingredient.ingredientId)).map((ingredient) => ingredient.ingredientId),
      );
      const result = await validateCustom(orderedIds);
      if (!result.valid) {
        setMessage(result.violations.map((violation) => violation.message).join(' '));
        const groupId = result.violations.find((violation) => violation.groupId !== null)?.groupId;
        const index = groups.findIndex((g) => g.groupId === groupId);
        if (index >= 0) setStep(index);
        return;
      }
      // 추천 조합과 같은 구성이면 그 조합의 사진을 장바구니 카드에 쓴다. 사진을 못 가져와도 담기는 계속한다.
      let imageUrl = null;
      if (result.matchedComboId !== null) {
        try {
          imageUrl = (await getComboDetail(result.matchedComboId)).imageUrl;
        } catch {
          imageUrl = null;
        }
      }
      const cartItem = {
        itemType: ITEM_TYPE.CUSTOM,
        itemName: result.itemName,
        unitPrice: result.price,
        ingredientIds: orderedIds,
        ingredients: result.items,
        sourceComboId: result.matchedComboId,
        imageUrl,
      };
      if (editItem) updateItem(editItem.cartItemId, cartItem);
      else addItem({ ...cartItem, quantity: 1 });
      navigate(ROUTES.CART);
    } catch (error) {
      setMessage(error?.message || '담지 못했어요. 다시 시도해 주세요.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleNext = () => (isLast ? handleSubmit() : setStep(step + 1));
  const handlePrev = () => (step > 0 ? setStep(step - 1) : goBack());

  const line = message || minError || notice;

  return (
    <div className={styles.root}>
      <BackButton onClick={goBack} />
      <span className={styles.steps}>{groups.map((g) => g.name).join(' → ')}</span>

      <ScreenTitle title="재료를 골라주세요" />

      <div className={styles.progress}>
        <StepProgress current={step + 1} total={groups.length} label={group.name} required={group.minSelect >= 1} />
      </div>

      <div className={styles.list} ref={listRef}>
        {group.ingredients.map((ingredient) => (
          <MaterialCard
            key={ingredient.ingredientId}
            ingredient={ingredient}
            hint={hintText(group)}
            selected={selectedSet.has(ingredient.ingredientId)}
            onToggle={() => handleToggle(ingredient)}
          />
        ))}
      </div>

      {line ? <p className={styles.message}>{line}</p> : null}

      <div className={styles.amount}>
        <span className={styles.amountLabel}>현재 금액</span>
        <span className={styles.amountValue}>{formatPrice(total)}</span>
      </div>

      <div className={styles.footer}>
        <ButtonRow>
          <Button variant="secondary" onClick={handlePrev}>
            이전 단계
          </Button>
          <Button disabled={Boolean(minError) || submitting} onClick={handleNext}>
            {isLast ? (editItem ? '수정 저장' : '담기') : '다음 단계'}
          </Button>
        </ButtonRow>
      </div>
    </div>
  );
}
