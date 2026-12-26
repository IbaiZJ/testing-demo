package hr.lendit.ui;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

/** Page object: the only place that knows how the page is built. */
class LendingPage {

    private final Page page;
    private final String baseUrl;

    LendingPage(Page page, String baseUrl) {
        this.page = page;
        this.baseUrl = baseUrl;
    }

    void open() {
        page.navigate(baseUrl);
    }

    void addItem(String name) {
        page.getByTestId("new-item-name").fill(name);
        page.getByTestId("add-item-button").click();
    }

    void enterBorrower(String name) {
        page.getByTestId("borrower-input").fill(name);
    }

    void lend(long itemId) {
        lendButton(itemId).click();
    }

    Locator message() {
        return page.getByTestId("message");
    }

    /** Searches only in the list, because the message also contains the name of a new item. */
    Locator listedItem(String name) {
        return page.locator("#items").getByText(name);
    }

    Locator statusOf(long itemId) {
        return page.getByTestId("item-" + itemId + "-status");
    }

    Locator lendButton(long itemId) {
        return page.getByTestId("lend-button-" + itemId);
    }
}
