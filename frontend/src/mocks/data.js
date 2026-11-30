// 목 기초 데이터. API명세.md 3장의 예시 값을 기준으로 한다. 모든 값은 설계 예시다.
// 밥·콩·살사·토핑의 최소·최대 선택 수는 시드 미확정(DB설계 6.3의 3)이라 임의 값이다.

export const INGREDIENT_GROUPS = [
  {
    groupId: 1, name: '형태', stepOrder: 1, minSelect: 1, maxSelect: 1, required: true, priceType: 'EXTRA',
    ingredients: [
      { ingredientId: 1, name: '볼', price: 0, available: true },
      { ingredientId: 2, name: '부리또', price: 0, available: true },
      { ingredientId: 3, name: '타코', price: 0, available: true },
      { ingredientId: 4, name: '샐러드', price: 0, available: true },
    ],
  },
  {
    groupId: 2, name: '밥', stepOrder: 2, minSelect: 0, maxSelect: 1, required: false, priceType: 'EXTRA',
    ingredients: [
      { ingredientId: 5, name: '백미', price: 0, available: true },
      { ingredientId: 6, name: '현미', price: 0, available: true },
    ],
  },
  {
    groupId: 3, name: '콩', stepOrder: 3, minSelect: 0, maxSelect: 2, required: false, priceType: 'EXTRA',
    ingredients: [
      { ingredientId: 7, name: '블랙빈', price: 0, available: true },
      { ingredientId: 8, name: '핀토빈', price: 0, available: true },
    ],
  },
  {
    groupId: 4, name: '프로틴', stepOrder: 4, minSelect: 1, maxSelect: 1, required: true, priceType: 'BASE',
    ingredients: [
      { ingredientId: 9, name: '치킨', price: 12800, available: true },
      { ingredientId: 10, name: '스테이크', price: 14800, available: true },
      { ingredientId: 11, name: '바바코아', price: 14800, available: false },
      { ingredientId: 12, name: '카르니타스', price: 13800, available: true },
      { ingredientId: 13, name: '소프리타스(비건)', price: 12800, available: true },
    ],
  },
  {
    groupId: 5, name: '살사', stepOrder: 5, minSelect: 0, maxSelect: 2, required: false, priceType: 'EXTRA',
    ingredients: [
      { ingredientId: 14, name: '살사 로하', price: 0, available: true },
      { ingredientId: 15, name: '살사 베르데', price: 0, available: true },
    ],
  },
  {
    groupId: 6, name: '토핑', stepOrder: 6, minSelect: 0, maxSelect: 3, required: false, priceType: 'EXTRA',
    ingredients: [
      { ingredientId: 16, name: '치즈', price: 0, available: true },
      { ingredientId: 17, name: '화이타 야채', price: 0, available: true },
      { ingredientId: 18, name: '과카몰리', price: 2000, available: true },
    ],
  },
];

// 추천 조합 정의. 가격과 품절 여부는 구성 재료로 계산한다. (3번은 바바코아가 품절이라 품절)
// 사진은 frontend/public/images/ 에 있다.
export const COMBO_DEFS = [
  { comboId: 1, name: '치킨 부리또 볼', description: '현미와 블랙빈을 올린 치킨 볼', imageUrl: '/images/combo-chicken-bowl.jpg', displayRank: 1, ingredientIds: [1, 6, 7, 9, 14, 16] },
  { comboId: 2, name: '스테이크 부리또', description: '스테이크와 화이타 야채 부리또', imageUrl: '/images/combo-steak-burrito.jpg', displayRank: 2, ingredientIds: [2, 6, 7, 10, 15, 17] },
  { comboId: 3, name: '바바코아 샐러드', description: null, imageUrl: '/images/combo-barbacoa-salad.jpg', displayRank: 3, ingredientIds: [4, 5, 7, 11, 15, 17] },
  { comboId: 4, name: '카르니타스 타코', description: null, imageUrl: '/images/combo-04.jpg', displayRank: 4, ingredientIds: [3, 8, 12, 14, 16] },
  { comboId: 5, name: '소프리타스 볼', description: '비건 볼', imageUrl: '/images/combo-05.jpg', displayRank: 5, ingredientIds: [1, 6, 7, 13, 15, 17] },
  { comboId: 6, name: '치킨 샐러드', description: null, imageUrl: '/images/combo-06.jpg', displayRank: 6, ingredientIds: [4, 7, 9, 14, 16] },
];

export const SIDE_MENUS = [
  { sideMenuId: 1, category: 'SIDE', name: '칩', description: null, price: 2500, imageUrl: '/images/side-chips.jpg', available: true },
  { sideMenuId: 2, category: 'SIDE', name: '과카몰리', description: null, price: 3500, imageUrl: '/images/side-guacamole.jpg', available: true },
  { sideMenuId: 3, category: 'DRINK', name: '콜라', description: null, price: 2500, imageUrl: '/images/drink-cola.jpg', available: true },
  { sideMenuId: 4, category: 'DRINK', name: '사이다', description: null, price: 2500, imageUrl: '/images/drink-cider.jpg', available: false },
];

// 테스트 회원 (멤버십 번호 8자리)
export const MEMBERS = [
  { memberNo: '12345678', nickname: '치폴레팬', points: 1250 },
  { memberNo: '87654321', nickname: '부리또러버', points: 300 },
];
