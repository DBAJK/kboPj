# KBO 팬 플랫폼 (kboPj)

> KBO 공식 기록을 자동 수집해 선수 기록·경기 스코어보드를 제공하고, 승부 예측·팀별 팬 게시판·포인트 게임을 결합한 야구 팬 웹 서비스

<!-- [확인 필요] 스코어보드 → 승부 예측 → 포인트 적립 흐름 GIF 1개 -->

## 개요

| 항목 | 내용 |
|---|---|
| 기간 | 2025.06.12 ~ 2025.06.22 |
| 인원 | 1인 (기획 · DB 설계 · 백엔드 · 화면 · 데이터 수집) |
| 구분 | 수업 과제 |

## 기술 스택

| 구분 | 기술 |
|---|---|
| Backend | Java 11, Spring MVC 5.3, MyBatis 3.5 |
| View | JSP, JSTL, JavaScript |
| DB | MariaDB |
| Data Collection | Python, Requests, BeautifulSoup, Selenium, pandas, APScheduler |
| WAS · Build | Tomcat, Maven |

## 주요 기능

- **선수 기록**: 타자 · 투수 · 수비 · 주루 4개 분야 기록 조회
- **스코어보드**: 날짜별 경기 결과, 이닝별 점수, 구장 정보 조회
- **승부 예측**: 경기 전 승리 팀 선택 → 경기 종료 후 판정, 적중 시 500포인트 지급
- **팬 게시판**: 가입 시 선택한 응원팀 기준으로 게시판 분리, 글 작성 · 수정 · 삭제 · 검색
- **숫자야구 게임**: 시도 횟수에 따라 포인트 지급
- **회원**: 회원가입(아이디 중복 확인, 응원팀 선택), 로그인, 내 정보 조회 · 수정

## 아키텍처

```
[KBO 공식 사이트]
      │  크롤링 (서버 기동 시 1회 + 매일 18:00 · 23:50)
      ▼
[Python 수집기] ── playerRecord.py : Requests + BeautifulSoup (선수 기록)
      │          └ scoreBoard.py  : Selenium (경기 스코어보드)
      ▼
[MariaDB] ◀── MyBatis ── [Spring MVC] ──▶ [JSP]
                           Controller → Service → DAO
```

```
src/main/java/com/pj/kboPj
 ├─ controller   # 화면 분기, 회원 · 게시판 · 예측 · 포인트 API
 ├─ service
 ├─ dao          # MyBatis Mapper 인터페이스
 ├─ vo
 └─ util         # PythonStartupRunner (기동 시 수집 스크립트 실행)
src/main/resources/mappers   # MyBatis XML
src/main/webapp/resources/python   # 수집 · 스케줄러 스크립트
```

## 기술적 의사결정

| 결정 | 내용 |
|---|---|
| 수집과 서비스 분리 | 데이터 수집은 Python, 화면 · 비즈니스 로직은 Spring으로 나누고 DB를 공유 |
| 페이지 특성별 수집 도구 | 정적 기록 테이블은 Requests + BeautifulSoup, 스코어보드는 Selenium 사용 [확인 필요: 스코어보드가 동적 렌더링이라 선택했는지] |
| 이닝 점수 JSON 저장 | 연장 포함 최대 12이닝을 컬럼으로 펼치지 않고 팀별 이닝 · 합계(R · H · E · B)를 JSON으로 저장 |
| 예측 지연 판정 | 경기 종료 후 별도 작업 없이, 사용자 로그인 시점에 미판정 예측을 일괄 판정하고 포인트 정산 |
| 팀 단위 게시판 | 세션의 응원팀 ID로 조회 · 작성 범위를 제한해 팀별 커뮤니티로 운영 |

## 리팩토링 내역
- 루트 · 서블릿 컨텍스트의 컴포넌트 스캔 범위 분리 (서비스 · 수집 실행기 중복 생성으로 기동 시 수집이 2회 실행되던 문제 해결)
- DB 접속 정보를 환경변수 / db.properties로 분리, Java와 Python 수집기가 같은 설정을 사용
- 수집 스크립트 실행 경로를 PC별 절대경로에서 웹앱 기준 상대경로로 변경
- 숫자야구 정답 · 판정 · 포인트 계산을 클라이언트에서 서버로 이전, 포인트는 증분 UPDATE로만 갱신
- 팬 게시글 수정에 작성자 · 팀 검증 추가
- 회원정보 수정 대상을 요청 파라미터가 아닌 세션 사용자로 고정
- 비밀번호 BCrypt 해시 적용 (기존 평문 계정은 로그인 시 자동 전환)
- 승부 예측 판정 · 포인트 지급을 서비스 트랜잭션으로 분리하고 중복 정산 방지
- 비밀번호가 포함된 요청의 브라우저 콘솔 출력 제거
- IDE · 로컬 톰캣 설정 파일 추적 해제, 매퍼 파일명 정리

## 실행 방법

```bash
# 1. DB 생성
#    [확인 필요] 현재 저장소에 DDL 없음 → sql/schema.sql 추가 예정
mysql -u <user> -p < sql/schema.sql

# 2. Python 수집기 의존성
pip install pandas pymysql requests beautifulsoup4 selenium webdriver-manager mysql-connector-python apscheduler

# 3. 접속 정보 설정 (리팩토링 후 환경변수 방식)
export KBO_DB_URL=... KBO_DB_USER=... KBO_DB_PASSWORD=...

# 4. 빌드 · 배포
mvn clean package
# target/*.war → Tomcat 배포, 기동 시 수집 스크립트 1회 실행

# 5. 정기 수집 (선택)
python src/main/webapp/resources/python/pythonScheduler.py
```
