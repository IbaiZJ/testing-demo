package hr.lendit.ui;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import hr.lendit.support.TestApi;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@Tag("ui")
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = ".+")   // skipped when no application is running
class LoanUiTest {

    private static final String BASE_URL = System.getenv("BASE_URL");

    static Playwright playwright;
    static Browser browser;

    BrowserContext context;
    Page page;
    LendingPage lendingPage;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch();   // headless by default
    }

    @AfterAll
    static void closeBrowser() {
        browser.close();
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext();             // a fresh, isolated "browser profile" for each test
        page = context.newPage();
        lendingPage = new LendingPage(page, BASE_URL);
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @Test
    void addingAnItemShowsItInTheList() {
        String name = "Ladder-" + UUID.randomUUID();
        lendingPage.open();

        lendingPage.addItem(name);

        assertThat(lendingPage.message()).hasText("Added " + name);
        assertThat(lendingPage.listedItem(name)).isVisible();
    }

    @Test
    void lendingAnItemMarksItAsLentOut() throws Exception {
        long itemId = createItem("Drill");
        String borrower = "ana-" + UUID.randomUUID();
        lendingPage.open();

        lendingPage.enterBorrower(borrower);
        lendingPage.lend(itemId);

        assertThat(lendingPage.message()).hasText("Lent to " + borrower);
        assertThat(lendingPage.statusOf(itemId)).hasText("Lent out");
        assertThat(lendingPage.lendButton(itemId)).isDisabled();
        page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get("target/screenshots/lent-out.png")));
    }

    @Test
    void aBlankBorrowerIsRejectedAndTheItemStaysAvailable() throws Exception {
        long itemId = createItem("Saw");
        lendingPage.open();

        lendingPage.lend(itemId);

        assertThat(lendingPage.message()).hasText(Pattern.compile("^Error:"));
        assertThat(lendingPage.statusOf(itemId)).hasText("Available");
    }

    @Test
    void anItemLentByOneUserCannotBeLentByAnother() throws Exception {
        long itemId = createItem("Tent");
        lendingPage.open();
        lendingPage.enterBorrower("ana-" + UUID.randomUUID());
        lendingPage.lend(itemId);
        assertThat(lendingPage.statusOf(itemId)).hasText("Lent out");

        try (BrowserContext otherUser = browser.newContext()) {
            LendingPage otherPage = new LendingPage(otherUser.newPage(), BASE_URL);
            otherPage.open();

            assertThat(otherPage.statusOf(itemId)).hasText("Lent out");
            assertThat(otherPage.lendButton(itemId)).isDisabled();
        }
    }

    /** Prepares the data through the API: the page is only used for what is being tested. */
    private long createItem(String name) throws Exception {
        return new TestApi(BASE_URL).createItem(name + "-" + UUID.randomUUID());
    }
}
