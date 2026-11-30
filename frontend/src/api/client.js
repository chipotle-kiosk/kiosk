// fetch 래퍼와 오류 객체. API명세.md 1.2(공통 규칙), 4장(오류 응답)을 따른다.

const BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '');

// true이면 엔드포인트 함수가 서버 대신 src/mocks 의 목 데이터를 반환한다.
export const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true';

// 서버 오류 응답({ error: { code, message, retryable, details, data } })을 파싱한 오류 객체.
// 402(PAYMENT_DECLINED), 503(PAYMENT_RESULT_UNKNOWN)도 같은 형태로 던지며 data를 그대로 전달한다.
// 서버에 연결하지 못하면 status 0, code 'NETWORK_ERROR', retryable true.
// 오류 본문을 해석하지 못하면 code 'INVALID_RESPONSE'.
export class ApiError extends Error {
  constructor({ status = 0, code, message, retryable = false, details = [], data = null }) {
    super(message || code || 'API 오류');
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.retryable = retryable;
    this.details = details;
    this.data = data;
  }
}

// 직원 키(X-Staff-Key)는 코드에 넣지 않고, 직원 화면에서 입력받아 메모리에만 보관한다.
let staffKey = null;
export const setStaffKey = (key) => {
  staffKey = key ? String(key) : null;
};
export const clearStaffKey = () => {
  staffKey = null;
};
export const hasStaffKey = () => staffKey !== null;

function buildUrl(path, query) {
  const url = `${BASE_URL}${path}`;
  if (!query) return url;
  const params = new URLSearchParams();
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value));
  });
  const queryString = params.toString();
  return queryString ? `${url}?${queryString}` : url;
}

const networkError = () =>
  new ApiError({ status: 0, code: 'NETWORK_ERROR', message: '서버에 연결하지 못했어요.', retryable: true });

// staff: true 이면 X-Staff-Key 헤더를 붙인다.
export async function request(method, path, { query, body, staff = false } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (staff && staffKey) headers['X-Staff-Key'] = staffKey;

  let response;
  let text;
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
    text = await response.text();
  } catch {
    throw networkError();
  }

  let payload = null;
  let parsed = true;
  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      parsed = false;
    }
  }

  if (!response.ok) {
    const error = parsed && payload ? payload.error : null;
    if (error && typeof error === 'object') {
      throw new ApiError({
        status: response.status,
        code: error.code,
        message: error.message,
        retryable: Boolean(error.retryable),
        details: Array.isArray(error.details) ? error.details : [],
        data: error.data ?? null,
      });
    }
    throw new ApiError({
      status: response.status,
      code: 'INVALID_RESPONSE',
      message: '서버 응답을 해석하지 못했어요.',
      retryable: response.status >= 500,
    });
  }

  if (!parsed) {
    throw new ApiError({
      status: response.status,
      code: 'INVALID_RESPONSE',
      message: '서버 응답을 해석하지 못했어요.',
      retryable: false,
    });
  }
  return payload;
}
