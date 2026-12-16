# gallery-web-qa · 작품 접수 서비스 UI 자동화

[DjangoGallery](https://github.com/MooDellun/DjangoGallery)의 작가 화면과 관리자 화면을 Chrome에서 검증하는 Java 테스트 프로젝트입니다. Selenium WebDriver로 로그인, 이미지 업로드, 수정본 제출을 수행하고 JUnit 5로 표시된 **작품 수와 검수 상태**를 확인합니다.

같은 작품이라도 작가와 관리자가 확인할 정보가 다릅니다. 승인된 작품에 수정본을 제출하면 작가 화면에는 최신 접수본 한 건만 남아야 하고, 관리자 화면에서는 승인본과 접수본을 구분할 수 있어야 합니다. 두 화면은 독립된 데이터로 검사합니다.

## 자동화한 시나리오

| 테스트 | 시작 조건과 동작 | 통과 기준 |
| --- | --- | --- |
| [관리자 로그인 폼](src/test/java/AdminLoginSmokeTest.java) | 로그인하지 않고 관리자 URL에 접근 | 사용자명과 비밀번호 입력란이 보이고 비밀번호 필드의 타입이 `password` |
| [관리자 접수 이력](src/test/java/AdminLoginSmokeTest.java) | 관리자로 로그인해 목록에서 제목이 `Good`인 행 조회 | 표시 순서와 관계없이 승인 1건, 접수 1건 |
| [작가 신규 접수](src/test/java/ArtistRevisionTest.java) | 고유한 제목과 설명, [샘플 이미지](src/test/resources/images/sample-artwork.png)를 제출 | 해당 제목이 정확히 1건이고 상태가 접수 |
| [작가 수정본 제출](src/test/java/ArtistRevisionTest.java) | 승인된 작품의 설명을 수정해 제출 | 제출 전 승인 1건, 제출 후 같은 제목의 접수 1건만 표시 |

공개 도록에서 이전 승인본이 언제 교체되는지는 서버의 [Django 테스트](https://github.com/MooDellun/DjangoGallery/blob/main/artworks/test_catalog.py)에서 별도로 검증합니다.

## 빠른 실행 · 로그인 폼 확인

JDK 21과 Chrome을 권장합니다. 저장소에 포함된 Gradle Wrapper를 사용합니다. [테스트 대상 서버](https://github.com/MooDellun/DjangoGallery)를 먼저 실행한 뒤 Windows PowerShell에서 아래 명령을 입력합니다. 첫 테스트는 계정이나 작품 데이터가 필요 없습니다.

```powershell
git clone https://github.com/MooDellun/gallery-web-qa.git
cd gallery-web-qa
.\\gradlew.bat test --tests "AdminLoginSmokeTest.showsLoginFormWhenOpeningAdminWithoutSession" --rerun-tasks
```

기본 접속 주소는 작가 화면 `http://127.0.0.1:8000/`, 관리자 화면 `http://127.0.0.1:8000/admin/`입니다. 서버 주소가 다르면 각각 `QA_INTAKE_URL`과 `QA_ADMIN_URL`로 지정합니다.

## 전체 테스트 준비

테스트가 실제 작품을 만들고 검수 상태를 변경합니다. 전용 로컬 DB와 테스트 계정을 사용하세요.

### 1. 계정과 작품 준비

관리자 계정과 일반 작가 계정을 각각 준비합니다. 작가로 작품을 제출하고 관리자 화면에서 승인합니다. 다음 두 작품은 서로 다른 용도로 사용합니다.

| 작품 제목 | 준비 순서 | 실행 직전 확인할 상태 |
| --- | --- | --- |
| `Good` | 최초 제출 → 승인 → 제목을 유지하고 수정본 제출 | 관리자 목록 첫 페이지에 같은 제목의 승인 1건과 접수 1건이 보임 |
| `QA-Revision` | 테스트에 사용할 작가 계정으로 최초 제출 → 승인 | 작가의 내 접수 내역에 같은 제목이 승인 1건으로 표시됨 |

`Good`은 관리자 테스트 코드에 고정된 제목입니다. 작가 수정본 테스트에는 별도의 제목을 사용해야 두 테스트의 시작 조건이 충돌하지 않습니다.

### 2. PowerShell에서 환경변수 설정

아래 명령은 현재 세션에서 계정을 입력받습니다. 비밀번호는 입력 시 화면에 표시되지 않으며 테스트 프로세스에 환경변수로 전달됩니다.

```powershell
$env:QA_ADMIN_USERNAME = Read-Host "관리자 아이디"
$env:QA_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "관리자 비밀번호" -AsSecureString)).Password
$env:QA_ARTIST_USERNAME = Read-Host "작가 아이디"
$env:QA_ARTIST_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "작가 비밀번호" -AsSecureString)).Password
$env:QA_ARTWORK_TITLE = "QA-Revision"
```

### 3. 실행 및 결과 확인

```powershell
.\\gradlew.bat test --rerun-tasks
Start-Process .\\build\\reports\\tests\\test\\index.html
```

`--rerun-tasks`는 이전 Gradle 실행 결과가 있어도 브라우저 테스트를 다시 수행합니다. 테스트가 끝나면 계정 정보를 설정한 터미널을 닫습니다.

## 반복 실행 시 확인할 점

- **수정본 테스트**는 실행 후 작품을 접수 상태로 남깁니다. 다시 실행하기 전에 관리자 화면에서 최신 접수본을 승인하거나, 다른 승인 작품의 제목으로 `QA_ARTWORK_TITLE`을 변경합니다.
- **신규 접수 테스트**는 UUID로 제목을 구분합니다. 생성한 작품은 자동으로 지우지 않으므로 반복 실행하면 데이터가 누적됩니다.
- **관리자 이력 테스트**는 현재 목록 페이지의 행만 읽습니다. 결과가 예상과 다르면 `Good` 두 건이 모두 첫 페이지에 있는지, 같은 제목의 다른 작품이 있는지 확인합니다.

## 테스트 설계

- `WebDriverWait`으로 로그인 폼과 접수 내역 등 필요한 요소가 표시될 때까지 최대 10초간 기다립니다.
- 작품 제목으로 행을 찾은 뒤 건수와 상태를 각각 검증합니다. 기존 승인 행이 함께 남아 있는 오류도 확인할 수 있습니다.
- 테스트별로 ChromeDriver를 생성하고 `finally`에서 종료합니다. 브라우저 세션은 분리되지만 서버 데이터는 공유합니다.

다음 개선 과제는 실행 전에 승인 작품을 자동으로 생성하고 종료 후 데이터를 정리해 반복 실행 시 수동 준비를 줄이는 것입니다.
