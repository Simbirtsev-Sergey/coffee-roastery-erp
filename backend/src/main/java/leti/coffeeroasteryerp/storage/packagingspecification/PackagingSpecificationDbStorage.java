package leti.coffeeroasteryerp.storage.packagingspecification;

import leti.coffeeroasteryerp.dto.catalog.Catalog.ItemCategory;
import leti.coffeeroasteryerp.dto.catalog.PackagingSpecification;
import leti.coffeeroasteryerp.dto.catalog.PackagingSpecification.Request;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Repository
public class PackagingSpecificationDbStorage implements PackagingSpecificationStorage {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Autowired
    public PackagingSpecificationDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<PackagingSpecification> findAll() {
        Map<Long, List<PackagingSpecification.Material>> materials = new HashMap<>();
        jdbc.query("""
                SELECT m.specification_id, m.item_id, i.name, i.unit, m.quantity
                FROM packaging_spec_materials m JOIN catalog_items i ON i.id = m.item_id
                ORDER BY i.name, i.id
                """, row -> {
            materials.computeIfAbsent(row.getLong("specification_id"), id -> new ArrayList<>())
                    .add(new PackagingSpecification.Material(row.getLong("item_id"), row.getString("name"),
                            row.getString("unit"), decimal(row.getBigDecimal("quantity"))));
        });
        return jdbc.query("""
                SELECT s.id, f.id AS finished_id, f.name AS finished_name, c.id AS coffee_id, c.name AS coffee_name,
                       s.net_weight_kg
                FROM packaging_specifications s JOIN catalog_items f ON f.id = s.finished_item_id
                JOIN catalog_items c ON c.id = s.roasted_coffee_id ORDER BY f.name, s.id
                """, (row, index) -> new PackagingSpecification(row.getLong("id"), row.getLong("finished_id"),
                row.getString("finished_name"), row.getLong("coffee_id"), row.getString("coffee_name"),
                decimal(row.getBigDecimal("net_weight_kg")), materials.getOrDefault(row.getLong("id"), List.of())));
    }

    @Override
    public void save(final Long id, final Request request) throws BadRequestException {
        if (id != null && jdbc.queryForList("SELECT id FROM packaging_specifications WHERE id = ? FOR UPDATE",
                Long.class, id).isEmpty()) {
            throw new NotFoundException("Спецификация фасовки не найдена");
        }
        validateItems(request);
        final long specId;
        try {
            if (id == null) {
                specId = jdbc.queryForObject("""
                        INSERT INTO packaging_specifications (finished_item_id, roasted_coffee_id, net_weight_kg)
                        VALUES (?, ?, ?) RETURNING id
                        """, Long.class, request.finishedItemId(), request.roastedCoffeeId(), request.netWeightKg());
            } else {
                specId = id;
                jdbc.update("""
                        UPDATE packaging_specifications SET finished_item_id = ?, roasted_coffee_id = ?, net_weight_kg = ? WHERE id = ?
                        """, request.finishedItemId(), request.roastedCoffeeId(), request.netWeightKg(), id);
                jdbc.update("DELETE FROM packaging_spec_materials WHERE specification_id = ?", id);
            }
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("У этой готовой продукции уже есть спецификация фасовки");
        }

        jdbc.batchUpdate("INSERT INTO packaging_spec_materials (specification_id, item_id, quantity) VALUES (?, ?, ?)",
                request.materials(), request.materials().size(), (statement, material) -> {
                    statement.setLong(1, specId);
                    statement.setLong(2, material.itemId());
                    statement.setBigDecimal(3, material.quantity());
                });
    }

    @Override
    public void delete(final long id) {
        try {
            if (jdbc.update("DELETE FROM packaging_specifications WHERE id = ?", id) == 0) {
                throw new NotFoundException("Спецификация фасовки не найдена");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Спецификация фасовки используется в производстве");
        }
    }

    private void validateItems(final Request request) throws BadRequestException {
        List<Long> materialIds = request.materials().stream().map(PackagingSpecification.MaterialRequest::itemId).distinct().toList();
        if (materialIds.size() != request.materials().size()) {
            throw new BadRequestException("Каждый упаковочный материал указывается один раз");
        }
        List<Long> ids = Stream.concat(Stream.of(request.finishedItemId(), request.roastedCoffeeId()), materialIds.stream())
                .distinct().toList();
        Map<Long, ItemCategory> categories = namedJdbc.query("""
                SELECT id, category FROM catalog_items WHERE id IN (:ids) ORDER BY id FOR SHARE
                """, Map.of("ids", ids), (ResultSetExtractor<Map<Long, ItemCategory>>) row -> {
            Map<Long, ItemCategory> result = new HashMap<>();
            while (row.next()) {
                result.put(row.getLong("id"), ItemCategory.valueOf(row.getString("category")));
            }
            return result;
        });

        if (categories.get(request.finishedItemId()) != ItemCategory.FINISHED_GOODS) {
            throw new BadRequestException("Выберите позицию категории «Готовая продукция»");
        }
        if (categories.get(request.roastedCoffeeId()) != ItemCategory.ROASTED_COFFEE) {
            throw new BadRequestException("Выберите позицию категории «Обжаренный кофе»");
        }
        if (materialIds.stream().anyMatch(id -> categories.get(id) != ItemCategory.PACKAGING)) {
            throw new BadRequestException("Нормы расхода задаются для упаковочных материалов");
        }
    }

    private static String decimal(final BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
