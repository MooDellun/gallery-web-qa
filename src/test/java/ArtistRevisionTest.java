import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.nio.file.Path;
import java.util.UUID;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArtistRevisionTest {

    @Test
    @DisplayName("작가가 제목과 설명, 사진을 제출하면 내 접수 내역에 접수 1건이 표시된다")
    void showsPendingArtworkAfterSubmission() {
        String username = requiredEnv("QA_ARTIST_USERNAME");
        String password = requiredEnv("QA_ARTIST_PASSWORD");
        String intakeUrl = System.getenv().getOrDefault(
                "QA_INTAKE_URL", "http://127.0.0.1:8000/"
        );
        String title = "QA-신규접수-" + UUID.randomUUID();

        var photoResource = ArtistRevisionTest.class.getResource("/images/sample-artwork.png");
        if (photoResource == null) {
            throw new IllegalStateException(
                    "src/test/resources/images/sample-artwork.png 파일을 확인하세요."
            );
        }
        Path photoPath;
        try {
            photoPath = Path.of(photoResource.toURI());
        } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException("테스트 이미지 경로를 읽을 수 없습니다.", e);
        }

        WebDriver driver = new ChromeDriver();
        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            driver.get(intakeUrl);

            WebElement usernameInput = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.name("username"))
            );
            WebElement loginForm = usernameInput.findElement(By.xpath("./ancestor::form"));
            usernameInput.sendKeys(username);
            loginForm.findElement(By.name("password")).sendKeys(password);
            clickSubmit(loginForm);

            WebElement titleInput = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.id("id_title"))
            );
            WebElement submissionForm = titleInput.findElement(By.xpath("./ancestor::form"));
            titleInput.sendKeys(title);
            submissionForm.findElement(By.name("source_text"))
                    .sendKeys("신규 접수 자동화 테스트용 작품 설명입니다.");
            submissionForm.findElement(By.name("photo"))
                    .sendKeys(photoPath.toAbsolutePath().toString());
            clickSubmit(submissionForm);

            List<WebElement> rows = findWorkRows(wait, title);
            assertEquals(1, rows.size(), "제출한 작품이 내 접수 내역에 한 건이어야 한다: " + title);
            assertEquals("접수", readStatus(rows.get(0)), "새로 제출한 작품의 상태: " + title);
        } finally {
            driver.quit();
        }
    }

    @Test
    @DisplayName("작가가 승인 작품의 수정본을 제출하면 작품실에 최신 접수 건만 표시된다")
    void showsLatestPendingRevisionAfterResubmission() {
        String title = requiredEnv("QA_ARTWORK_TITLE");
        String username = requiredEnv("QA_ARTIST_USERNAME");
        String password = requiredEnv("QA_ARTIST_PASSWORD");
        String intakeUrl = System.getenv().getOrDefault(
                "QA_INTAKE_URL", "http://127.0.0.1:8000/"
        );

        WebDriver driver = new ChromeDriver();
        try {
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            driver.get(intakeUrl);

            WebElement usernameInput = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.name("username"))
            );
            WebElement loginForm = usernameInput.findElement(By.xpath("./ancestor::form"));
            usernameInput.sendKeys(username);
            loginForm.findElement(By.name("password")).sendKeys(password);
            clickSubmit(loginForm);

            List<WebElement> before = findWorkRows(wait, title);
            assertEquals(1, before.size(), "수정 전 작품실에 표시된 대상 작품 수");
            assertEquals("승인", readStatus(before.get(0)), "수정 전 작품 상태");
            before.get(0).findElement(By.linkText("수정본 제출")).click();

            WebElement sourceText = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.name("source_text"))
            );
            sourceText.clear();
            sourceText.sendKeys("QA 자동화로 변경한 작품 설명입니다.");
            clickSubmit(sourceText.findElement(By.xpath("./ancestor::form")));

            List<WebElement> after = findWorkRows(wait, title);
            assertEquals(1, after.size(), "수정 제출 후 작품실에 표시된 대상 작품 수");
            assertEquals("접수", readStatus(after.get(0)), "수정 제출 후 최신 작품 상태");
        } finally {
            driver.quit();
        }
    }

    private List<WebElement> findWorkRows(WebDriverWait wait, String title) {
        WebElement history = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//section[h2[normalize-space()='내 접수 내역']]")
        ));
        return history.findElements(By.cssSelector("li")).stream()
                .filter(row -> row.findElement(By.tagName("span"))
                        .getText().startsWith(title + " · "))
                .toList();
    }

    private String readStatus(WebElement row) {
        // 작품실의 표시 형식은 "제목 · 상태 · 제출 시각"이다.
        return row.findElement(By.tagName("span")).getText().split(" · ", 3)[1].strip();
    }

    private void clickSubmit(WebElement form) {
        form.findElement(By.cssSelector(
                "button[type='submit'], button:not([type]), input[type='submit']"
        )).click();
    }

    private String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " 환경 변수를 설정하세요.");
        }
        return value;
    }
}