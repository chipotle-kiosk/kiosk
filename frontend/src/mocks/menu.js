// API명세 #1~#5 목. 담당: UI-01~05
// validateSelection / resolveName 은 주문 목(orders.js)과 목 저장소(store.js)도 사용한다.
import { COMBO_DEFS, INGREDIENT_GROUPS, SIDE_MENUS } from './data.js';
import { apiError, clone, makeViolation } from './helpers.js';

const INGREDIENT_BY_ID = new Map();
INGREDIENT_GROUPS.forEach((group) => {
  group.ingredients.forEach((ingredient) => {
    INGREDIENT_BY_ID.set(ingredient.ingredientId, {
      ...ingredient,
      groupId: group.groupId,
      groupName: group.name,
      stepOrder: group.stepOrder,
    });
  });
});

const COMBOS_BY_RANK = [...COMBO_DEFS].sort((a, b) => a.displayRank - b.displayRank);

function buildCombo(def) {
  const ingredients = def.ingredientIds.map((id) => INGREDIENT_BY_ID.get(id));
  const unavailableIngredientIds = ingredients.filter((i) => !i.available).map((i) => i.ingredientId);
  return {
    def,
    ingredients,
    price: ingredients.reduce((sum, i) => sum + i.price, 0),
    unavailableIngredientIds,
    available: unavailableIngredientIds.length === 0,
  };
}

// GET /api/menu/combos  (순위 상위 6개)
export async function getCombos() {
  const combos = COMBOS_BY_RANK.slice(0, 6).map((def) => {
    const combo = buildCombo(def);
    return {
      comboId: def.comboId,
      name: def.name,
      description: def.description,
      imageUrl: def.imageUrl,
      displayRank: def.displayRank,
      price: combo.price,
      available: combo.available,
      ingredients: combo.ingredients.map((i) => ({ ingredientId: i.ingredientId, name: i.name, stepOrder: i.stepOrder })),
    };
  });
  return { combos };
}

// GET /api/menu/combos/{comboId}
export async function getComboDetail(comboId) {
  const id = Number(comboId);
  if (!Number.isInteger(id)) throw apiError(400, 'INVALID_REQUEST', '조합 번호 형식이 올바르지 않아요.');
  const def = COMBO_DEFS.find((c) => c.comboId === id);
  if (!def) throw apiError(404, 'COMBO_NOT_FOUND', '없는 추천 조합이에요.');
  const combo = buildCombo(def);
  return {
    comboId: def.comboId,
    name: def.name,
    description: def.description,
    imageUrl: def.imageUrl,
    displayRank: def.displayRank,
    price: combo.price,
    available: combo.available,
    unavailableIngredientIds: combo.unavailableIngredientIds,
    ingredients: combo.ingredients.map((i) => ({
      ingredientId: i.ingredientId,
      name: i.name,
      groupId: i.groupId,
      groupName: i.groupName,
      stepOrder: i.stepOrder,
      price: i.price,
      available: i.available,
    })),
  };
}

// GET /api/menu/ingredient-groups
export async function getIngredientGroups() {
  return { groups: clone(INGREDIENT_GROUPS) };
}

// GET /api/menu/side-menus
export async function getSideMenus(category) {
  if (category !== undefined && category !== null && category !== '' && !['SIDE', 'DRINK'].includes(category)) {
    throw apiError(400, 'INVALID_REQUEST', 'category는 SIDE 또는 DRINK여야 해요.');
  }
  const list = SIDE_MENUS.filter((menu) => !category || menu.category === category);
  return { sideMenus: clone(list) };
}

// 메뉴명 규칙 (API명세 3.5): 선택 재료가 어떤 추천 조합과 정확히 같으면 조합명, 아니면 "직접 만든 {형태}".
export function resolveName(items) {
  const selectedIds = new Set(items.map((i) => i.ingredientId));
  const matched = COMBOS_BY_RANK.find(
    (def) => def.ingredientIds.length === selectedIds.size && def.ingredientIds.every((id) => selectedIds.has(id)),
  );
  if (matched) return { itemName: matched.name, matchedComboId: matched.comboId };
  const forms = items.filter((i) => i.stepOrder === 1).map((i) => i.name);
  return { itemName: `직접 만든 ${forms.length > 0 ? forms.join('·') : '메뉴'}`, matchedComboId: null };
}

const rangeText = (min, max) => (min === max ? `${min}개` : `${min}~${max}개`);

// 재료 선택 검증과 가격 계산. 서버 규칙(DB설계 5.2, API명세 3.5)을 따른다.
export function validateSelection(ingredientIds) {
  const violations = [];
  const seen = new Set();
  const selected = [];

  ingredientIds.map(Number).forEach((id) => {
    if (seen.has(id)) {
      violations.push(makeViolation({ code: 'INGREDIENT_DUPLICATED', message: '같은 재료를 두 번 선택할 수 없어요.', ingredientId: id }));
      return;
    }
    seen.add(id);
    const ingredient = INGREDIENT_BY_ID.get(id);
    if (!ingredient) {
      violations.push(makeViolation({ code: 'INGREDIENT_NOT_FOUND', message: '없는 재료예요.', ingredientId: id }));
      return;
    }
    if (!ingredient.available) {
      violations.push(
        makeViolation({
          code: 'INGREDIENT_UNAVAILABLE',
          message: `${ingredient.name}은(는) 품절이에요.`,
          groupId: ingredient.groupId,
          ingredientId: id,
        }),
      );
    }
    selected.push(ingredient);
  });

  INGREDIENT_GROUPS.forEach((group) => {
    const count = selected.filter((i) => i.groupId === group.groupId).length;
    if (count < group.minSelect || count > group.maxSelect) {
      violations.push(
        makeViolation({
          code: 'INGREDIENT_COUNT_VIOLATION',
          message: `${group.name}은(는) ${rangeText(group.minSelect, group.maxSelect)}를 선택해야 해요.`,
          groupId: group.groupId,
          min: group.minSelect,
          max: group.maxSelect,
          selected: count,
        }),
      );
    }
  });

  const items = selected.map((i) => ({
    ingredientId: i.ingredientId,
    name: i.name,
    groupId: i.groupId,
    stepOrder: i.stepOrder,
    price: i.price,
  }));
  const price = items.reduce((sum, i) => sum + i.price, 0);
  const valid = violations.length === 0;
  const naming = valid ? resolveName(items) : { itemName: null, matchedComboId: null };

  return { valid, price, itemName: naming.itemName, matchedComboId: naming.matchedComboId, items, violations };
}

// GET /api/menu/custom/validate?ingredientIds=...
export async function validateCustom(ingredientIds) {
  if (!Array.isArray(ingredientIds) || ingredientIds.length === 0 || ingredientIds.some((id) => !Number.isInteger(Number(id)))) {
    throw apiError(400, 'INVALID_REQUEST', 'ingredientIds는 재료 ID 목록이어야 해요.');
  }
  return validateSelection(ingredientIds);
}
