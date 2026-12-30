# TimeTrainer

할 일마다 예상 시간을 적고 실제 걸린 시간을 재서, 둘의 차이를 기록으로 비교하는 작업 시간 관리 웹 서비스입니다.

저장소 이름 `todo-pe`의 `pe`는 Time Perspective의 Perspective에서 따왔습니다.

- **형태**: 개인 프로젝트 (기획, 화면 설계, 개발, 배포)
- **기간**: 2022.11 ~ 2024.02
- **배포**: AWS Lightsail, Nginx, SSL

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 할 일 관리 | 제목, 내용, 예상 시간 등록과 수정, 제목 검색 |
| 시간 측정 | 시작, 일시정지, 계속, 완료. 진행 중인 할 일은 목록에서 경과 시간을 초 단위로 표시 |
| 예상과 실제 비교 | 완료한 이력마다 예상 시간과 실제 시간을 꺾은선 그래프로 표시 |
| 이력 관리 | 완료 시각을 고치면 총 소요 시간을 다시 계산. 이력 삭제 가능 |
| 회원 | 회원가입, 로그인, 로그아웃. 본인의 할 일만 조회하고 수정 가능 |

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| Backend | Java 17, Spring Boot 3.0.6, Spring MVC, Spring Data JPA, Spring Security 6 |
| Frontend | Thymeleaf, jQuery, Materialize CSS, Chart.js |
| Database | MySQL 8.0 |
| Build | Gradle |

## 할 일의 상태 변화

```mermaid
stateDiagram-v2
    [*] --> STANDBY: 등록
    STANDBY --> ING: 시작
    ING --> PAUSE: 일시정지
    PAUSE --> ING: 계속
    ING --> STANDBY: 완료
```

완료한 할 일은 대기(`STANDBY`) 상태로 돌아갑니다. 같은 일을 다시 시작할 수 있고, 실행할 때마다 이력이 하나씩 쌓입니다.

기능별 흐름도: [등록](timetodo-flowchart/adding%20tasks.png) · [시작](timetodo-flowchart/starting%20task.png) · [일시정지](timetodo-flowchart/pausing%20task.png) · [재시작](timetodo-flowchart/restarting%20task.png) · [완료](timetodo-flowchart/task%20completion.png) · [이력 수정](timetodo-flowchart/task%20history%20edit.png)

## 데이터 모델

```mermaid
erDiagram
    SITE_USER ||--o{ TASK : "등록"
    SITE_USER ||--o{ TASK_MEASURES : "실행"
    TASK ||--o{ TASK_MEASURES : "실행 이력"

    SITE_USER {
        bigint id PK
        varchar user_id UK
        varchar email UK
        varchar password "BCrypt 해시"
    }
    TASK {
        bigint id PK
        bigint site_user_id FK
        varchar subject
        varchar description
        int estimated_at "예상 시간(분)"
        varchar status "STANDBY, ING, PAUSE"
    }
    TASK_MEASURES {
        bigint id PK
        bigint task_id FK
        bigint site_user_id FK
        int estimated_at "시작할 때의 예상 시간(분)"
        datetime start_time
        datetime pause_time
        datetime continue_time
        datetime complete_time
        int elapsed_paused_time "일시정지까지 누적(초)"
        int total_elapsed_time "총 소요 시간(초)"
    }
```

할 일(`TASK`)과 실행 이력(`TASK_MEASURES`)을 나눴습니다. 예상 시간을 이력에도 저장하므로, 나중에 할 일의 예상 시간을 바꿔도 지난 기록은 그대로 남습니다.

## 구현에서 볼 부분

- **일시정지를 뺀 시간 계산**: 일시정지할 때마다 직전 구간을 누적하고, 완료할 때 마지막 구간을 더해 총 소요 시간을 구합니다. ([TaskMeasuresService](src/main/java/com/meohin/todo_pe/service/TaskMeasuresService.java))
- **할 일별 최신 이력 조회**: 할 일마다 가장 최근 이력 하나를 네이티브 쿼리로 함께 조회해 목록의 타이머에 사용합니다. ([TaskWithMeasuresRepository](src/main/java/com/meohin/todo_pe/repository/TaskWithMeasuresRepository.java))
- **접근 제어**: 할 일과 이력 요청마다 로그인한 사용자가 소유자인지 서버에서 확인합니다. ([TaskController](src/main/java/com/meohin/todo_pe/controller/TaskController.java))
- **인증**: `AuthenticationProvider`를 직접 구현했고, 비밀번호는 BCrypt로 해시해 저장합니다. ([MySQLAuthenticationProvider](src/main/java/com/meohin/todo_pe/config/MySQLAuthenticationProvider.java))

## 실행 방법

JDK 17과 MySQL 8.0이 필요합니다.

1. 데이터베이스를 만듭니다.

   ```sql
   CREATE DATABASE todo_pe CHARACTER SET utf8mb4;
   ```

2. `src/main/resources/application.properties`를 만듭니다. 이 파일은 Git에 올라가지 않습니다.

   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/todo_pe
   spring.datasource.username=사용자명
   spring.datasource.password=비밀번호
   spring.jpa.hibernate.ddl-auto=update
   ```

3. 실행한 뒤 <http://localhost:8080>에 접속해 회원가입한 뒤 로그인합니다.

   ```bash
   ./gradlew bootRun
   ```

## 알려진 제한

- 할 일을 한 번에 하나만 진행하도록 막는 검사는 브라우저에서만 합니다.
- 할 일 자체를 삭제하는 기능은 없습니다. 이력만 삭제할 수 있습니다.
- `TodoPeApplicationTests`는 특정 데이터가 든 DB를 전제로 해서 새 DB에서는 실패합니다. DB 없이 돌릴 수 있는 테스트는 `./gradlew test --tests '*SignupTests'`입니다.
