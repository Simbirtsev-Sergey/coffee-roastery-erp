package leti.coffeeroasteryerp.storage.roastdegree;

import leti.coffeeroasteryerp.dto.catalog.RoastDegree;

import java.util.List;

public interface RoastDegreeStorage {
    List<RoastDegree> findAll();

    void save(Long id, RoastDegree.Request request);

    void delete(long id);
}
