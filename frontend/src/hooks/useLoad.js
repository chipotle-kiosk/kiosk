import { useCallback, useEffect, useState } from 'react';

// 목록·상세를 불러오는 공용 훅.
//   const [state, reload] = useLoad(load, enabled);
//   state: { status: 'loading' | 'ready' | 'error', data }
// load는 Promise를 반환하는 함수다. 인자가 필요하면 useCallback으로 감싸서 넘긴다(바뀌면 다시 불러온다).
// enabled가 false이면 불러오지 않는다. reload()로 다시 불러온다.
export default function useLoad(load, enabled = true) {
  const [state, setState] = useState({ status: 'loading', data: null });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!enabled) return undefined;
    let ignore = false;
    setState({ status: 'loading', data: null });
    load()
      .then((data) => {
        if (!ignore) setState({ status: 'ready', data });
      })
      .catch((error) => {
        if (!ignore) setState({ status: 'error', data: null, error });
      });
    return () => {
      ignore = true;
    };
  }, [load, enabled, attempt]);

  const reload = useCallback(() => setAttempt((count) => count + 1), []);
  return [state, reload];
}
