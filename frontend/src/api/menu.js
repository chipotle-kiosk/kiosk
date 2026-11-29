// API명세 #1~#5 (메뉴). 담당: UI-01~05
import * as mock from '../mocks/menu.js';
import { USE_MOCK, request } from './client.js';

// #1 GET /api/menu/combos
export const getCombos = () => (USE_MOCK ? mock.getCombos() : request('GET', '/menu/combos'));

// #2 GET /api/menu/combos/{comboId}
export const getComboDetail = (comboId) =>
  USE_MOCK ? mock.getComboDetail(comboId) : request('GET', `/menu/combos/${encodeURIComponent(comboId)}`);

// #3 GET /api/menu/ingredient-groups
export const getIngredientGroups = () =>
  USE_MOCK ? mock.getIngredientGroups() : request('GET', '/menu/ingredient-groups');

// #4 GET /api/menu/side-menus  (category: 'SIDE' | 'DRINK', 생략하면 전체)
export const getSideMenus = (category) =>
  USE_MOCK ? mock.getSideMenus(category) : request('GET', '/menu/side-menus', { query: { category } });

// #5 GET /api/menu/custom/validate?ingredientIds=1,6,7  (ingredientIds: 숫자 배열)
export const validateCustom = (ingredientIds) =>
  USE_MOCK
    ? mock.validateCustom(ingredientIds)
    : request('GET', '/menu/custom/validate', { query: { ingredientIds: (ingredientIds || []).join(',') } });
