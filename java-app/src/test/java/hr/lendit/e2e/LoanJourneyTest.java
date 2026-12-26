package hr.lendit.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import hr.lendit.support.TestApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@Tag("e2e")
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = ".+")   // skipped when no application is running
class LoanJourneyTest {

    private final TestApi api = new TestApi(System.getenv("BASE_URL"));

    @Test
    void aBorrowerCanLendAndReturnAnItem() throws Exception {
        long itemId = api.createItem("Projector");
        String borrower = "ana-" + UUID.randomUUID();

        // lend
        var lend = api.post("/loans", TestApi.lendJson(itemId, borrower));
        assertThat(lend.statusCode()).isEqualTo(201);
        int loanId = JsonPath.read(lend.body(), "$.id");
        assertThat(TestApi.isAvailable(api.get("/items/" + itemId).body())).isFalse();

        // a second loan of the same item is rejected
        var second = api.post("/loans", TestApi.lendJson(itemId, "marko"));
        assertThat(second.statusCode()).isEqualTo(409);

        // return
        var returned = api.post("/loans/" + loanId + "/return", "");
        assertThat(returned.statusCode()).isEqualTo(200);
        assertThat(TestApi.isAvailable(api.get("/items/" + itemId).body())).isTrue();
    }

    @Test
    void aBorrowerWithThreeLoansMustReturnOneBeforeTheNext() throws Exception {
        String borrower = "ana-" + UUID.randomUUID();
        int firstLoanId = lend(api.createItem("Book 1"), borrower);
        lend(api.createItem("Book 2"), borrower);
        lend(api.createItem("Book 3"), borrower);
        long fourthItem = api.createItem("Book 4");

        // the fourth loan is rejected
        var rejected = api.post("/loans", TestApi.lendJson(fourthItem, borrower));
        assertThat(rejected.statusCode()).isEqualTo(409);

        // after returning one item, the same loan is accepted
        var returned = api.post("/loans/" + firstLoanId + "/return", "");
        assertThat(returned.statusCode()).isEqualTo(200);
        var accepted = api.post("/loans", TestApi.lendJson(fourthItem, borrower));
        assertThat(accepted.statusCode()).isEqualTo(201);
    }

    @Test
    void invalidRequestsAreRejectedAndChangeNothing() throws Exception {
        long itemId = api.createItem("Lamp " + UUID.randomUUID());
        List<Object> itemsBefore = JsonPath.read(api.get("/items").body(), "$[*]");

        // a blank item name is rejected
        var blankName = api.post("/items", "{\"name\":\"   \"}");
        assertThat(blankName.statusCode()).isEqualTo(400);

        // a blank borrower is rejected
        var blankBorrower = api.post("/loans", TestApi.lendJson(itemId, "   "));
        assertThat(blankBorrower.statusCode()).isEqualTo(400);

        // no item was created and none was lent
        List<Object> itemsAfter = JsonPath.read(api.get("/items").body(), "$[*]");
        assertThat(itemsAfter).isEqualTo(itemsBefore);
    }

    /** Lends an item and returns the id of the loan. */
    private int lend(long itemId, String borrower) throws Exception {
        var response = api.post("/loans", TestApi.lendJson(itemId, borrower));
        assertThat(response.statusCode()).isEqualTo(201);
        return JsonPath.read(response.body(), "$.id");
    }
}
