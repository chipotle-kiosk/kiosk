import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { getMember } from '../api/index.js';
import { BackButton, Button, Card, ScreenTitle } from '../components/common/index.js';
import Keypad from '../components/membership/Keypad.jsx';
import { ROUTES } from '../constants/routes.js';
import { useCart } from '../context/CartContext.jsx';
import styles from './MembershipPage.module.css';

const MEMBER_NO_LENGTH = 8;
const MASKED_DIGITS = 4; // 조회에 성공하면 앞 4자리는 가리고 뒤 4자리만 보여준다.

// UI-07 멤버십 조회 (/membership)
//  - 숫자 키패드로 8자리를 입력하고 [조회]하면 닉네임·포인트·마스킹된 번호를 보여준다.
//  - 조회에 성공하면 버튼이 [이 회원으로 계속]으로 바뀌고, 누르면 회원 정보를 저장하고 UI-08로 이동한다.
//  - [비회원으로 진행]은 회원 정보 없이 UI-08로 이동한다.
//  - 입력한 번호와 회원 정보는 CartContext에 있어서 120초 무입력 초기화 때 함께 지워진다.
export default function MembershipPage() {
  const navigate = useNavigate();
  const { items, orderType, member, memberInput, setMemberInput, setMember, clearMember } = useCart();

  // 이미 회원 정보가 저장된 상태로 다시 들어오면 조회 결과를 그대로 보여준다.
  const [result, setResult] = useState(() =>
    member ? { maskedMemberNo: member.maskedMemberNo, nickname: member.nickname, points: member.points ?? null } : null,
  );
  const [loading, setLoading] = useState(false);
  const [errorText, setErrorText] = useState('');

  // 장바구니가 비어 있으면 이 화면에 머물 수 없다. (주문 완료 후 뒤로가기 등)
  if (items.length === 0) {
    return <Navigate to={orderType ? ROUTES.MENU : ROUTES.START} replace />;
  }

  const found = result !== null;

  // 입력이 바뀌면 이전 조회 결과와 오류를 지운다.
  const changeInput = (next) => {
    setMemberInput(next);
    setResult(null);
    setErrorText('');
    if (member) clearMember();
  };

  const handleDigit = (digit) => {
    if (loading || memberInput.length >= MEMBER_NO_LENGTH) return;
    changeInput(memberInput + digit);
  };

  const handleDelete = () => {
    if (loading || memberInput.length === 0) return;
    changeInput(memberInput.slice(0, -1));
  };

  const handleLookup = async () => {
    setLoading(true);
    setErrorText('');
    try {
      setResult(await getMember(memberInput));
    } catch (error) {
      setResult(null);
      setErrorText(
        error?.status === 404 || error?.code === 'MEMBER_NOT_FOUND'
          ? '회원을 찾을 수 없어요'
          : '잠시 후 다시 시도해 주세요',
      );
    } finally {
      setLoading(false);
    }
  };

  const handleContinue = () => {
    setMember({
      memberNo: memberInput,
      maskedMemberNo: result.maskedMemberNo,
      nickname: result.nickname,
      points: result.points,
    });
    navigate(ROUTES.PAYMENT);
  };

  const handleGuest = () => {
    clearMember();
    setMemberInput('');
    navigate(ROUTES.PAYMENT);
  };

  const cells = Array.from({ length: MEMBER_NO_LENGTH }, (_, index) => {
    const digit = memberInput[index] ?? '';
    return found && digit && index < MASKED_DIGITS ? '•' : digit;
  });

  const mainDisabled = !found && (memberInput.length < MEMBER_NO_LENGTH || loading);
  const mainLabel = found ? '이 회원으로 계속' : loading ? '조회 중...' : '조회';

  return (
    <div className={styles.root}>
      <BackButton onClick={() => navigate(ROUTES.CART)} />

      <ScreenTitle title="멤버십이 있나요?" subtitle="선택 입력 · 비회원 주문 가능" />

      <div className={styles.cells} aria-label="멤버십 번호 8자리">
        {cells.map((cell, index) => (
          <span key={index} className={styles.cell}>
            {cell}
          </span>
        ))}
      </div>

      <div className={styles.keypad}>
        <Keypad onDigit={handleDigit} onDelete={handleDelete} />
      </div>

      <div className={styles.status}>
        {found ? (
          <Card>
            <span className={styles.memberCard}>
              <span className={styles.memberTop}>
                <span className={styles.nickname}>{result.nickname}</span>
                <span className={styles.masked}>{result.maskedMemberNo}</span>
              </span>
              {typeof result.points === 'number' ? (
                <span className={styles.points}>보유 포인트 {result.points.toLocaleString('ko-KR')} P</span>
              ) : null}
            </span>
          </Card>
        ) : null}
        {errorText ? (
          <p className={styles.error} role="alert">
            {errorText}
          </p>
        ) : null}
      </div>

      <div className={styles.footer}>
        <Button fullWidth disabled={mainDisabled} onClick={found ? handleContinue : handleLookup}>
          {mainLabel}
        </Button>
        <button type="button" className={styles.guest} onClick={handleGuest}>
          비회원으로 진행
        </button>
      </div>
    </div>
  );
}
