package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.RoastDegree;
import leti.coffeeroasteryerp.storage.RoastDegreeStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoastDegreeService {
    private final RoastDegreeStorage storage;

    @Autowired
    public RoastDegreeService(final RoastDegreeStorage storage) {
        this.storage = storage;
    }

    public List<RoastDegree> findAll() {
        return storage.findAll();
    }

    public void save(final Long id, final RoastDegree.Request request) {
        storage.save(id, request);
    }

    public void delete(final long id) {
        storage.delete(id);
    }
}
