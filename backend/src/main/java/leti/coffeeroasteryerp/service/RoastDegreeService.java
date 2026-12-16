package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.RoastDegree;
import leti.coffeeroasteryerp.storage.roastdegree.RoastDegreeStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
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
        log.info("Сохранена степень обжарки: {}", id == null ? "новая запись" : "№" + id);
    }

    public void delete(final Long id) {
        storage.delete(id);
        log.info("Удалена степень обжарки №{}", id);
    }
}
