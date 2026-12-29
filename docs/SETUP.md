# 개발 환경 세팅 (VS Code)

새로 이 저장소를 받은 팀원이 로컬에서 서버를 띄우기 위한 준비물과 절차입니다.

## 1. 준비물 설치

| 항목 | 확인 방법 | 비고 |
|---|---|---|
| JDK 11 | `java -version` | 11.x가 아니면 설치/버전 전환 필요 |
| Maven | `mvn -version` | 없으면 아래 "Maven 설치" 참고 |
| VS Code + Java 확장팩 | Extensions에서 "Extension Pack for Java" 설치 | `.vscode/extensions.json`에 추천 목록 있음 |
| Oracle Database (로컬) | - | 아래 2번 참고 |

`mvn`/`java`를 PATH에 새로 추가했다면, **VS Code와 터미널을 완전히 껐다 켜야** 반영됩니다. ("창 다시 로드"로는 안 됨 — 작업표시줄에서 완전히 종료 후 재실행)

### Maven 설치

1. https://maven.apache.org/download.cgi 에서 **Binary zip archive** 다운로드
   (직접 링크 예시: `https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip`)
2. 원하는 위치에 압축 풀기 (예: `C:\tools\apache-maven-3.9.16`)
   - ⚠️ Windows 기본 압축 풀기는 폴더를 한 번 더 감싸는 경우가 있습니다. 압축을 푼 뒤 그 폴더 안에 **바로 `bin` 폴더가 있는지** 확인하세요. `C:\tools\apache-maven-3.9.16\apache-maven-3.9.16\bin`처럼 한 번 더 들어가야 한다면, 3번에서 PATH에 넣을 경로도 그 안쪽 `bin`으로 맞춰야 합니다.
3. PATH에 `bin` 폴더 추가:
   - Windows 검색 → "환경 변수" → "시스템 환경 변수 편집" → "환경 변수..." 버튼
   - **사용자 변수** 목록에 `Path`가 이미 있습니다. 그 줄을 클릭해서 선택한 뒤 **"편집"**을 누르세요.
     - ⚠️ 여기서 **"새로 만들기"를 누르면 안 됩니다.** 그러면 기존 `Path` 값을 덮어써서 다른 프로그램 경로(자바 등)가 없어질 수 있어요. 반드시 기존 `Path`를 선택 → 편집으로 들어가야 합니다.
   - 편집 창이 뜨면 그 안에서 **"새로 만들기"**를 눌러 `bin` 폴더 경로(예: `C:\tools\apache-maven-3.9.16\bin`)를 한 줄 추가하고 확인
4. **VS Code와 열려 있던 터미널을 전부 완전히 종료**했다가 다시 켜기
5. 새 터미널에서 `mvn -version` 실행해서 버전이 뜨는지 확인
   - 안 뜬다면: (1) 정말 새 창인지, (2) 2번에서 폴더가 이중으로 중첩된 건 아닌지, (3) `echo $env:Path`(PowerShell)에 그 경로가 실제로 포함돼 있는지 확인

## 2. DB

팀 공유 DB(Oracle)를 함께 씁니다. 접속 정보는 `src/main/webapp/WEB-INF/spring/root-context.xml`에 이미 들어 있어서 별도로 로컬에 DB를 설치할 필요는 없습니다.

```
jdbc:log4jdbc:oracle:thin:@192.168.0.181:1521:XE
```

같은 사무실/네트워크(또는 VPN)에 있어야 `192.168.0.181`로 접속됩니다. 접속이 안 되면 기존 팀원에게 네트워크 연결 방법을 확인하세요.

관리자 정지 시 특정 피드·댓글만 삭제 안내로 보존하려면 `docs/sql/2026-09-30_feed_admin_moderation.sql`을 공유 DB에 한 번 실행해야 합니다.

신고 처리로 숨긴 피드를 일반 관리자 삭제와 구분하려면 `docs/sql/2026-10-02_report_hidden_feed.sql`도 공유 DB에 한 번 실행해야 합니다.

같은 회원의 다른 글·댓글을 각각 신고할 수 있게 하려면 `docs/sql/2026-10-01_report_unique_content_id.sql`을 공유 DB에 한 번 실행해야 합니다.

## 3. 설정 파일

외부 API 키는 저장소에 올리지 않습니다. `src/main/resources`의 예시 파일을 복사한 뒤 직접 발급받은 값을 채우세요.

```powershell
cd src/main/resources
Copy-Item kakao.properties.example kakao.properties
Copy-Item octomo.properties.example octomo.properties
Copy-Item portone.properties.example portone.properties
```

| 파일 | 용도 |
|---|---|
| `kakao.properties` | 카카오 로그인 |
| `octomo.properties` | 휴대폰 본인인증 |
| `portone.properties` | 결제 (PortOne V2) |

값을 비워 둬도 서버는 뜨고 해당 기능만 동작하지 않습니다. 단, `kakao.properties`와 `octomo.properties`는 파일이 없으면 서버가 뜨지 않으니 꼭 만들어 두세요. 발급 위치는 각 예시 파일의 주석을 참고하세요.

> 실제 값이 들어간 `*.properties` 파일은 `.gitignore`에 등록되어 있습니다. 커밋하지 마세요.

## 4. VS Code에서 실행

1. 이 프로젝트 폴더를 VS Code로 엽니다.
2. `Ctrl+Shift+B` (기본 빌드 태스크 실행) → 자동으로 `mvn clean package cargo:run` 실행
3. 터미널에 `Tomcat 9.x Embedded started on port [8081]`이 뜨면 준비 완료
4. 브라우저에서 <http://localhost:8081/controller/login> 접속

종료할 때는 그 터미널 탭에서 `Ctrl+C`.

디버깅하려면 `Terminal > Run Task... > Run App (Tomcat, Debug port 8000)` 실행 후, 왼쪽 "Run and Debug" 패널에서 **"Attach to Tomcat (mvnDebug, port 8000)"**을 실행하세요.

## 5. 자주 겪는 문제

- **`mvn`을 찾을 수 없음**: 대부분 VS Code/터미널을 완전히 재시작 안 해서입니다. 그래도 안 되면 PATH에 등록한 경로에 실제로 `mvn.cmd`가 있는지 확인하세요 (압축 풀 때 폴더가 이중으로 생겼을 수 있음). "Maven 설치" 항목 참고.
- **로그인 페이지는 뜨는데 아무 경로나 눌러도 404**: 서버(Tomcat)는 떴지만 애플리케이션 배포가 실패한 상태입니다. 터미널 로그에서 `ORA-01017` 같은 DB 로그인 에러가 있는지 확인하세요 — DB 접속 정보가 안 맞는 경우입니다.
- **`NoClassDefFoundError: ... DefaultJvmLauncher`로 실행이 안 됨**: 직접적인 원인이 아니라 그 앞에 있는 다른 에러(대부분 `Invalid configuration dir ... target\cargo\configurations\tomcat9x`)의 부작용입니다. 이전 실행이 남긴 `target/cargo` 폴더가 있으면 Cargo가 재사용을 거부해서 생깁니다. `mvn clean package cargo:run`으로 실행하면(태스크에 이미 반영됨) 매번 `target`을 지우고 시작해서 안 생깁니다.
- **`Address already in use: 8081`**: 이미 그 포트로 뭔가 떠 있는 것. 본인 PC에서 다른 걸 쓰고 있다면 `pom.xml`의 `cargo-maven3-plugin` 설정에서 `cargo.servlet.port` 값을 바꾸면 됩니다.
- **로그인만 하면 500 에러**: Servlet 버전 문제였던 적이 있습니다(내장 Tomcat이 Servlet 3.1 미만이면 `HttpServletRequest.changeSessionId()`가 없어서 발생). 지금 설정(cargo-maven3-plugin + Tomcat 9)은 이미 해결된 상태이니, 만약 다시 발생하면 `pom.xml`의 Tomcat 플러그인 설정이 바뀌지 않았는지 확인하세요.
