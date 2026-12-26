package hr.lendit.web;

import hr.lendit.domain.*;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class LendItController {

    public record CreateItemRequest(String name) {}
    public record LendRequest(long itemId, String borrower) {}

    private final ItemRepository items;
    private final LoanService loanService;

    public LendItController(ItemRepository items, LoanService loanService) {
        this.items = items;
        this.loanService = loanService;
    }

    @GetMapping("/items")
    public List<Item> items() {
        return items.findAll();
    }

    @GetMapping("/items/{id}")
    public Item item(@PathVariable long id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Item " + id + " not found."));
    }

    @PostMapping("/items")
    public ResponseEntity<Item> createItem(@RequestBody CreateItemRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Name is required.");
        }
        Item item = items.add(request.name().trim());
        return ResponseEntity.created(URI.create("/items/" + item.id())).body(item);
    }

    @PostMapping("/loans")
    public ResponseEntity<Loan> lend(@RequestBody LendRequest request) {
        Loan loan = loanService.lend(request.itemId(), request.borrower());
        return ResponseEntity.created(URI.create("/loans/" + loan.id())).body(loan);
    }

    @PostMapping("/loans/{id}/return")
    public ReturnResult returnLoan(@PathVariable long id) {
        return loanService.returnLoan(id);
    }
}
