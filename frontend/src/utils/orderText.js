// 주문 항목 목록을 한 줄로 줄여 표시한다. 항목은 { itemName, quantity } 형태다.
//   1건: '치킨 부리또 볼 ×1'
//   2건 이상: '치킨 부리또 볼 외 1건'
export function summarizeItems(items) {
  if (!items || items.length === 0) return '';
  const [first] = items;
  if (items.length === 1) return `${first.itemName} ×${first.quantity}`;
  return `${first.itemName} 외 ${items.length - 1}건`;
}
