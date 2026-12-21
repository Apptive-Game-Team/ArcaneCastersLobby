# ArcaneCasters Lobby Server

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white) ![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-5B912D?style=flat-square&logo=springboot&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white) ![Redis](https://img.shields.io/badge/Redis-D82C20?style=flat-square&logo=redis&logoColor=white)

**ArcaneCasters**의 매칭과 경기 배정을 담당하는 로비 서버

[전체 프로젝트](https://github.com/Apptive-Game-Team/ArcaneCasters) · [게임 플레이](https://theevilent.itch.io/arcane-casters) · [아키텍처](#시스템-아키텍처) · [핵심 설계](#핵심-설계) · [시작하기](#시작하기) · [테스트](#테스트)

## 시스템 아키텍처

![매칭과 경기 배정을 담당하는 로비 서버와 연동 서비스](docs/architecture/lobby-system.svg)

- **대기열 등록** — 플레이어의 [매칭 요청](docs/api/matching-api.md)을 Redis 티켓으로 관리
- **경기 배정** — 상대가 정해지면 게임 서버에 경기 생성을 요청하고 양쪽에 접속 정보 전달
- **경기 종료** — [종료된 경기의 티켓](src/main/kotlin/com/wordonline/matching/matching/service/LostSessionRecovery.kt)만 양쪽에서 해제해 재매칭 허용

## 핵심 설계

- **[인증](src/main/java/com/wordonline/matching/global/config/WebSecurityConfig.java)** — 계정 서버가 공개한 JWKS로 JWT 검증
- **[연습 대전](docs/api/matching-api.md)** — 선택한 난이도에 맞춰 봇을 배정하고 보유 카드로 구성한 덱 검증
- **[진행도](docs/api/player-progression.md)** — 플레이어별 성장 정보와 보상 관리

## 시작하기

- **개발 환경** — JDK 21, PostgreSQL, Redis, 계정 서버, 게임 서버
- **[서버 설정](src/main/resources/application.yml)** — 환경 변수

| 용도 | 환경 변수 |
| --- | --- |
| 로비 서버 | `PORT` |
| PostgreSQL | `DATABASE_URL` (R2DBC), `DATABASE_USERNAME`, `DATABASE_PASSWORD` |
| Redis | `REDIS_HOST`, `REDIS_PORT` |
| 서버 연동 | `ACCOUNT_SERVER_URL`, `JWT_FILE_PATH` (서버 간 인증용) |

```bash
./gradlew bootRun
```

## 테스트

```bash
./gradlew test
```

---

**ArcaneCasters** · [Overview](https://github.com/Apptive-Game-Team/ArcaneCasters) · [Client](https://github.com/Apptive-Game-Team/ArcaneCastersClient) · [Game](https://github.com/Apptive-Game-Team/ArcaneCastersGameRust) · **Lobby** · [Account](https://github.com/Apptive-Game-Team/AccountServer) · [Admin](https://github.com/Apptive-Game-Team/ArcaneCastersAdmin) · [Website](https://github.com/Apptive-Game-Team/theevilent) · [Database](https://github.com/Apptive-Game-Team/ArcaneCastersDatabase)
