# kiosk

치폴레 주문 키오스크. 소프트웨어공학(캡스톤디자인) 6조 치폴레.
고객용 1080×1920 세로 키오스크 화면과 직원 주문 관리 화면을 만듦.

## 구성
- `frontend/`: React(Vite)
- `backend/`: Java Spring Boot, MySQL
- `docs/`: `DB설계.md`(테이블, 주문·결제 규칙), `API명세.md`(화면별 호출 API). 개발은 이 두 문서를 기준으로 함

## 담당
| 이름 | 담당 |
|---|---|
| 김지우 | 프론트 세팅·공통(라우팅, API 클라이언트, 장바구니 상태, 120초 초기화), UI-01 주문 시작, UI-02 주문 유형 선택, UI-03 메뉴 목록, UI-04 추천 조합 상세, UI-05 재료 선택, 프론트 UI-06 장바구니, UI-07 멤버십 조회, UI-08 결제, UI-09 주문 완료, UI-10 직원 주문 관리 |
| 손수연 | 테스트, 발표 자료 제작 |
| 이의현 | 백엔드 세팅, DB 스키마·시드, 주문 생성·결제·주문 조회 API, 모의 결제 |
| 손채린(팀장) | 백엔드 메뉴 조회·재료 검증·멤버 조회 API, 직원 인증, 직원 주문 API, main merge |

## 실행
프론트
```
cd frontend
npm install
npm run dev
```
백엔드
(필요: JDK 21, Docker Desktop)
1. 루트에서 `.env.example`을 복사해 `.env`를 만들고 값을 채운다 (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `STAFF_API_KEY`). 로컬용이라 비밀번호와 키는 각자 정해도 된다.
2. MySQL 실행 (루트에서)
```
docker compose up -d
```
3. 백엔드 실행
```
cd backend
.\gradlew bootRun
```
- 시드 데이터: 테스트 회원 번호 `12345678`, `00001234`. 바바코아(재료)와 레모네이드(음료)는 품절 상태로 들어 있다.
- DB 직접 조회: `docker exec -it kiosk-mysql mysql --default-character-set=utf8mb4 -u kiosk -p kiosk` (옵션을 빼면 한글이 깨져 보인다)

## 브랜치 규칙
- `main`: 시연·제출용. 팀장(손채린)만 merge함
- `develop`: 통합 브랜치. 기능이 끝나면 여기로 합침
- `feature/이름-기능`: 작업 브랜치. develop에서 만들어 develop으로 합침 (예: `feature/jiwoo-ui05`)
- `fix/이름-내용`: 버그 수정 브랜치

## 커밋 메시지
`type: 내용` 형식. type은 feat, fix, docs, refactor, style, chore 중 하나.
예: `feat: UI-05 재료 선택 화면 구현`

## 작업 순서
1. `git checkout develop` → `git pull`
2. `git checkout -b feature/이름-기능`
3. 작업 후 커밋, `git push -u origin feature/이름-기능`
4. develop으로 PR을 만들고 팀원에게 알림 (시간이 없으면 팀장에게 merge 요청)
5. 프론트와 백엔드는 폴더가 달라 충돌이 적지만, develop을 자주 pull함

## 주의
- `.env`, 비밀번호, 직원 키는 절대 커밋하지 않음
- 문서를 고칠 때는 `docs/`만 수정하고 커밋 메시지는 `docs: 내용`으로 함
