package hr.lendit.domain;

import java.util.List;
import java.util.Optional;

public interface ItemRepository {
    Optional<Item> findById(long id);
    List<Item> findAll();
    Item add(String name);
    void update(Item item);
}
