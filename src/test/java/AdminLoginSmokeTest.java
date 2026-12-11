import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminLoginSmokeTest {

    @Test
    @DisplayName("로그아웃 상태에서 관리자 화면에 접근하면 로그인 폼이 표시된다")
    void showsLoginFormWhenOpeningAdminWithoutSession() {
        String adminUrl = System.getenv().getOrDefault(
                "QA_ADMIN_URL", "http://127.0.0.1:8000/admin/"
        );

        WebDriver driver = new ChromeDriver();
        try {
            driver.get(adminUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            WebElement form = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.id("login-form"))
            );

            WebElement username = form.findElement(By.name("username"));
            WebElement password = form.findElement(By.name("password"));

            assertTrue(username.isDisplayed(), "로그인 폼에 사용자명 입력란이 보여야 한다");
            assertTrue(password.isDisplayed(), "로그인 폼에 비밀번호 입력란이 보여야 한다");
            assertEquals("password", password.getDomAttribute("type"),
                    "비밀번호 입력란은 입력값을 가려야 한다");


        } finally {
            driver.quit();
        }
    }
    @Test
    @DisplayName("관리자 작품 목록에서 Good의 승인 건과 접수 건이 각각 하나씩 표시된다")
    void showsApprovedAndReceivedEntriesForGood() {
        String adminUrl = System.getenv().getOrDefault(
                "QA_ADMIN_URL", "http://127.0.0.1:8000/admin/"
        );
        String username = System.getenv("QA_ADMIN_USERNAME");
        String password = System.getenv("QA_ADMIN_PASSWORD");

        assertTrue(username != null && !username.isBlank(), "QA_ADMIN_USERNAME을 설정하세요");
        assertTrue(password != null && !password.isBlank(), "QA_ADMIN_PASSWORD를 설정하세요");

        WebDriver driver = new ChromeDriver();
        try {
            String listUrl = adminUrl.replaceAll("/+$", "") + "/artworks/artworkrevision/";
            driver.get(listUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            WebElement form = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.id("login-form"))
            );
            form.findElement(By.name("username")).sendKeys(username);
            form.findElement(By.name("password")).sendKeys(password);
            form.findElement(By.cssSelector("[type='submit']")).click();

            List<String> statuses = readStatusesForTitle(driver, "Good");

            assertEquals(
                    List.of("승인", "접수"),
                    statuses.stream().sorted().toList(),
                    "관리자 목록에서 제목이 Good인 작품의 상태가 예상과 다릅니다"
            );
        } finally {
            driver.quit();
        }
    }
    private List<String> readStatusesForTitle(WebDriver driver, String title) {
        WebElement table = new WebDriverWait(driver, Duration.ofSeconds(10))
                .until(ExpectedConditions.visibilityOfElementLocated(By.id("result_list")));

        List<String> statuses = new ArrayList<>();

        for (WebElement row : table.findElements(By.cssSelector("tbody tr"))) {
            String rowTitle = row.findElement(By.cssSelector("th.field-title a"))
                    .getText().strip();

            if (rowTitle.equals(title)) {
                String status = row.findElement(By.cssSelector("td.field-status"))
                        .getText().strip();
                statuses.add(status);
            }
        }

        return statuses;
    }
}

