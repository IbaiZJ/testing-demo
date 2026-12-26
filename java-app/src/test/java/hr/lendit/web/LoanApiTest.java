package hr.lendit.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import hr.lendit.support.TestApi;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoanApiTest {

    @Value("${local.server.port}")
    int port;

    private TestApi api() {
        return new TestApi("http://localhost:" + port);
    }

    @Test
    void lendingAnItem_returns201_andMakesTheItemUnavailable() throws Exception {
        long itemId = api().createItem("Drill");

        var response = api().post("/loans", TestApi.lendJson(itemId, "ana-1"));

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(TestApi.isAvailable(api().get("/items/" + itemId).body())).isFalse();
    }

    @Test
    void lendingTheSameItemTwice_returns409() throws Exception {
        long itemId = api().createItem("Ladder");
        api().post("/loans", TestApi.lendJson(itemId, "ana-2"));

        var second = api().post("/loans", TestApi.lendJson(itemId, "marko-2"));

        assertThat(second.statusCode()).isEqualTo(409);
    }

    @Test
    void lendingAnUnknownItem_returns404WithAnErrorMessage() throws Exception {
        var response = api().post("/loans", TestApi.lendJson(424242, "ana-3"));

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("not found");
    }

    @Test
    void creatingAnItemWithABlankName_returns400WithAnErrorMessage() throws Exception {
        var response = api().post("/items", "{\"name\":\"   \"}");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("Name is required");
    }

    @Test
    void lendingToABlankBorrower_returns400() throws Exception {
        long itemId = api().createItem("Saw");

        var response = api().post("/loans", TestApi.lendJson(itemId, "   "));

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void theFourthLoanOfABorrower_returns409() throws Exception {
        for (int i = 1; i <= 3; i++) {
            lend(api().createItem("Book " + i), "ana-4");
        }
        long fourthItem = api().createItem("Book 4");

        var response = api().post("/loans", TestApi.lendJson(fourthItem, "ana-4"));

        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void returningALoan_makesTheItemAvailableAgain() throws Exception {
        long itemId = api().createItem("Tent");
        long loanId = lend(itemId, "ana-5");

        var response = api().post("/loans/" + loanId + "/return", "");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(TestApi.isAvailable(api().get("/items/" + itemId).body())).isTrue();
    }

    @Test
    void returningTheSameLoanTwice_returns409() throws Exception {
        long loanId = lend(api().createItem("Bike"), "ana-6");
        api().post("/loans/" + loanId + "/return", "");

        var second = api().post("/loans/" + loanId + "/return", "");

        assertThat(second.statusCode()).isEqualTo(409);
    }

    @Test
    void theItemList_containsACreatedItem() throws Exception {
        api().createItem("Telescope");

        var response = api().get("/items");

        assertThat(response.statusCode()).isEqualTo(200);
        List<String> names = JsonPath.read(response.body(), "$[*].name");
        assertThat(names).contains("Telescope");
    }

    /** Lends an item and returns the id of the loan. */
    private long lend(long itemId, String borrower) throws Exception {
        var response = api().post("/loans", TestApi.lendJson(itemId, borrower));
        assertThat(response.statusCode()).isEqualTo(201);
        return ((Number) JsonPath.read(response.body(), "$.id")).longValue();
    }
}
