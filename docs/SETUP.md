# 개발 환경 세팅 (VS Code)

새로 이 저장소를 받은 팀원이 로컬에서 서버를 띄우기 위한 준비물과 절차입니다.

## 1. 준비물 설치

| 항목 | 확인 방법 | 비고 |
|---|---|---|
| JDK 11 | `java -version` | 11.x가 아니면 설치/버전 전환 필요 |
| Maven | `mvn -version` | 없으면 [Apache Maven](https://maven.apache.org/download.cgi) 다운로드 후 압축 풀고 `bin` 폴더를 PATH에 추가 |
| VS Code + Java 확장팩 | Extensions에서 "Extension Pack for Java" 설치 | `.vscode/extensions.json`에 추천 목록 있음 |
| Oracle Database (로컬) | - | 아래 2번 참고 |

`mvn`/`java`를 PATH에 새로 추가했다면, **VS Code와 터미널을 완전히 껐다 켜야** 반영됩니다.

## 2. DB

팀 공유 DB(Oracle)를 함께 씁니다. 접속 정보는 `src/main/webapp/WEB-INF/spring/root-context.xml`에 이미 들어 있어서 별도로 로컬에 DB를 설치할 필요는 없습니다.

```
jdbc:log4jdbc:oracle:thin:@localhost:1521:XE
계정: mingle / 1234
```

`localhost`로 되어 있으니, 팀에서 공유 DB에 접속할 때 쓰던 방식(VPN, SSH 터널 등)이 그대로 되어 있어야 접속됩니다. 그 부분이 안 되어 있다면 기존 팀원에게 접속 방법을 확인하세요.

## 3. 설정 파일

`jwt.properties` / `kakao.properties` / `octomo.properties`는 팀 내부에서 키를 공유하기로 해서 **저장소에 실제 값이 그대로 커밋되어 있습니다.** 따로 만들 필요 없이 pull만 하면 됩니다.

> 이 키들은 비공개 저장소 + 팀 공유를 전제로 커밋한 것입니다. 저장소가 외부에 공개되거나 유출되면 카카오/옥토모/JWT 키를 전부 재발급해야 합니다.
>
> 참고용으로 `src/main/resources/*.properties.example`도 남겨뒀습니다 (어떤 키가 필요한지 확인용, 실제 사용 안 함).

## 4. VS Code에서 실행

1. 이 프로젝트 폴더를 VS Code로 엽니다.
2. `Ctrl+Shift+B` (기본 빌드 태스크 실행) → 자동으로 `mvn package cargo:run` 실행
3. 터미널에 `Tomcat 9.x Embedded started on port [8081]`이 뜨면 준비 완료
4. 브라우저에서 <http://localhost:8081/controller/login> 접속

종료할 때는 그 터미널 탭에서 `Ctrl+C`.

디버깅하려면 `Terminal > Run Task... > Run App (Tomcat, Debug port 8000)` 실행 후, 왼쪽 "Run and Debug" 패널에서 **"Attach to Tomcat (mvnDebug, port 8000)"**을 실행하세요.

## 5. 자주 겪는 문제

- **`mvn`을 찾을 수 없음**: Maven 설치 후 PATH 반영을 위해 VS Code/터미널 재시작.
- **`Address already in use: 8081`**: 이미 그 포트로 뭔가 떠 있는 것. 본인 PC에서 다른 걸 쓰고 있다면 `pom.xml`의 `cargo-maven3-plugin` 설정에서 `cargo.servlet.port` 값을 바꾸면 됩니다.
- **로그인만 하면 500 에러**: Servlet 버전 문제였던 적이 있습니다(내장 Tomcat이 Servlet 3.1 미만이면 `HttpServletRequest.changeSessionId()`가 없어서 발생). 지금 설정(cargo-maven3-plugin + Tomcat 9)은 이미 해결된 상태이니, 만약 다시 발생하면 `pom.xml`의 Tomcat 플러그인 설정이 바뀌지 않았는지 확인하세요.
