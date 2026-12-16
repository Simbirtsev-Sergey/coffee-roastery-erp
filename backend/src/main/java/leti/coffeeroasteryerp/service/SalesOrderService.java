package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.sales.PricedLine;
import leti.coffeeroasteryerp.dto.sales.ReservedLot;
import leti.coffeeroasteryerp.dto.sales.SalesLot;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import leti.coffeeroasteryerp.dto.sales.SalesOrderRequest;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.catalog.CatalogStorage;
import leti.coffeeroasteryerp.storage.salesorder.SalesOrderStorage;
import leti.coffeeroasteryerp.storage.salesstock.SalesStockStorage;
import leti.coffeeroasteryerp.storage.warehouseoperation.WarehouseOperationStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static leti.coffeeroasteryerp.enums.StockLocation.FINISHED_GOODS_WAREHOUSE;

@Slf4j
@Service
public class SalesOrderService {
    private static final int PAGE_SIZE = 20;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Europe/Moscow");

    private final SalesOrderStorage orders;
    private final SalesStockStorage stock;
    private final WarehouseOperationStorage warehouse;
    private final CatalogStorage catalogStorage;

    public SalesOrderService(final SalesOrderStorage orders, final SalesStockStorage stock,
                             final WarehouseOperationStorage warehouse, final CatalogStorage catalogStorage) {
        this.orders = orders;
        this.stock = stock;
        this.warehouse = warehouse;
        this.catalogStorage = catalogStorage;
    }

    public Catalog getOrderOptions() {
        return catalogStorage.findSalesOptions();
    }

    @Transactional(rollbackFor = BadRequestException.class)
    public long createOrder(final SalesOrderRequest request, final long createdBy) throws BadRequestException {
        long id = orders.insertOrder(request.buyerId(), createdBy).orElseThrow(SalesOrderService::invalidBuyer);
        saveLines(id, request.lines());
        log.info("Создан заказ покупателя №{}, пользователь №{}", id, createdBy);
        return id;
    }

    @Transactional(rollbackFor = BadRequestException.class)
    public void updateOrder(final long id, final SalesOrderRequest request) throws BadRequestException {
        if (!"CREATED".equals(lockOrder(id))) {
            throw new ConflictException("Редактировать можно только заказ со статусом «Создан»");
        }
        if (!orders.updateBuyer(id, request.buyerId())) {
            throw invalidBuyer();
        }
        orders.deleteLines(id);
        saveLines(id, request.lines());
        log.info("Изменён заказ покупателя №{}", id);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SalesOrderDto.Page getOrders(final int page) {
        return new SalesOrderDto.Page(orders.findOrders(PAGE_SIZE, (page - 1L) * PAGE_SIZE), orders.countOrders(), PAGE_SIZE);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SalesOrderDto.Details getOrder(final long id) {
        SalesOrderDto order = orders.findOrder(id).orElseThrow(() -> notFound(id));
        return new SalesOrderDto.Details(order, orders.findLines(id).stream().map(PricedLine::toDto).toList(),
                stock.findReservations(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirm(final long id) {
        String status = lockOrder(id);
        if ("CONFIRMED".equals(status)) {
            return;
        }
        if (!"CREATED".equals(status)) {
            throw new ConflictException("Подтвердить можно только заказ со статусом «Создан»");
        }

        List<PricedLine> lines = orders.findLines(id);
        if (lines.isEmpty()) {
            throw new ConflictException("Добавьте хотя бы одну позицию заказа");
        }
        for (PricedLine line : lines) {
            if (line.unitPrice() == null) {
                throw new ConflictException("Нет продажной цены на дату заказа для позиции «" + line.name() + "»");
            }
        }

        Map<Long, List<SalesLot>> lotsByItem = stock.lockEligibleLots(id, LocalDate.now(BUSINESS_ZONE)).stream()
                .sorted(Comparator.comparing(SalesLot::expiresOn).thenComparingLong(SalesLot::id))
                .collect(Collectors.groupingBy(SalesLot::itemId));
        for (PricedLine line : lines) {
            reserveLine(id, line, lotsByItem.getOrDefault(line.itemId(), List.of()));
        }
        orders.fixPrices(id, lines);
        orders.updateStatus(id, "CONFIRMED");
        log.info("Заказ покупателя №{} подтверждён: цены зафиксированы, продукция зарезервирована", id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(final long id) {
        String status = lockOrder(id);
        if ("CANCELLED".equals(status)) {
            return;
        }
        if ("CONFIRMED".equals(status)) {
            stock.lockReservedLots(id);
            stock.release(id);
        } else if (!"CREATED".equals(status)) {
            throw new ConflictException("Отменить можно только созданный либо подтверждённый заказ");
        }
        orders.updateStatus(id, "CANCELLED");
        log.info("Заказ покупателя №{} отменён, резерв освобождён при его наличии", id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void ship(final long id) {
        String status = lockOrder(id);
        if ("SHIPPED".equals(status)) {
            return;
        }
        if (!"CONFIRMED".equals(status)) {
            throw new ConflictException("Отгрузить можно только подтверждённый заказ");
        }

        List<ReservedLot> reserved = stock.lockReservedLots(id);
        verifyFullReservation(id, reserved);
        LocalDate shipmentDate = LocalDate.now(BUSINESS_ZONE);
        for (ReservedLot lot : reserved) {
            if (lot.expiresOn() == null || lot.expiresOn().isBefore(shipmentDate)) {
                log.warn("Отгрузка заказа №{} отклонена: партия №{} не годна на дату {}", id, lot.id(), shipmentDate);
                throw new ConflictException("Партия «" + lot.number() + "» не годна на дату отгрузки");
            }
            var balance = warehouse.findBalance(lot.id(), FINISHED_GOODS_WAREHOUSE);
            if (balance.physical().compareTo(lot.quantity()) < 0 || balance.available().signum() < 0) {
                throw new ConflictException("Недостаточный остаток для отгрузки партии «" + lot.number() + "»");
            }
        }
        for (ReservedLot lot : reserved) {
            stock.writeShipmentMovement(id, lot);
        }
        stock.release(id);
        orders.markShipped(id);
        log.info("Заказ покупателя №{} отгружен, продукция списана по резерву", id);
    }

    private void reserveLine(final long id, final PricedLine line, final List<SalesLot> lots) {
        BigDecimal remaining = line.quantity();
        for (SalesLot lot : lots) {
            BigDecimal available = warehouse.findBalance(lot.id(), FINISHED_GOODS_WAREHOUSE).available()
                    .setScale(0, RoundingMode.DOWN);
            if (available.signum() <= 0) {
                continue;
            }
            BigDecimal quantity = remaining.min(available);
            stock.reserve(id, lot.id(), quantity);
            remaining = remaining.subtract(quantity);
            if (remaining.signum() == 0) {
                return;
            }
        }
        log.warn("Подтверждение заказа №{} отклонено: для позиции №{} не хватает {} упаковок",
                id, line.itemId(), remaining);
        throw new ConflictException("Недостаточно годной продукции для позиции «" + line.name() + "». Не хватает "
                + remaining.toPlainString() + " уп.");
    }

    private void verifyFullReservation(final long id, final List<ReservedLot> reserved) {
        Map<Long, BigDecimal> remaining = orders.findLines(id).stream()
                .collect(Collectors.toMap(PricedLine::itemId, PricedLine::quantity));
        for (ReservedLot lot : reserved) {
            BigDecimal quantity = remaining.get(lot.itemId());
            if (quantity == null || quantity.compareTo(lot.quantity()) < 0) {
                throw new ConflictException("Резерв не соответствует позициям заказа");
            }
            remaining.put(lot.itemId(), quantity.subtract(lot.quantity()));
        }
        if (reserved.isEmpty() || remaining.values().stream().anyMatch(quantity -> quantity.signum() != 0)) {
            throw new ConflictException("Для отгрузки нужен резерв на весь заказ");
        }
    }

    private void saveLines(final long id, final List<SalesOrderRequest.Line> lines) throws BadRequestException {
        Set<Long> itemIds = new HashSet<>();
        for (SalesOrderRequest.Line line : lines) {
            if (!itemIds.add(line.itemId())) {
                throw new BadRequestException("Каждую позицию можно добавить в заказ один раз");
            }
            if (!orders.insertLine(id, line.itemId(), line.quantity())) {
                throw new BadRequestException("Выберите позицию готовой продукции из справочника номенклатуры");
            }
        }
    }

    private String lockOrder(final long id) {
        return orders.findStatusForUpdate(id).orElseThrow(() -> notFound(id));
    }

    private static NotFoundException notFound(final long id) {
        return new NotFoundException("Заказ №" + id + " не найден");
    }

    private static BadRequestException invalidBuyer() {
        return new BadRequestException("Выберите покупателя из справочника контрагентов");
    }
}
