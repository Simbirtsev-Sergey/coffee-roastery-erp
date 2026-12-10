package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.catalog.RoastDegree;
import leti.coffeeroasteryerp.storage.RoastDegreeStorage;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalogs/roast-degrees")
public class RoastDegreeController {
    private final RoastDegreeStorage storage;

    public RoastDegreeController(final RoastDegreeStorage storage) {
        this.storage = storage;
    }

    @GetMapping
    public List<RoastDegree> list() {
        return storage.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@Valid @RequestBody final RoastDegree.Request request) {
        storage.save(null, request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable("id") final long id, @Valid @RequestBody final RoastDegree.Request request) {
        storage.save(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") final long id) {
        storage.delete(id);
    }
}
