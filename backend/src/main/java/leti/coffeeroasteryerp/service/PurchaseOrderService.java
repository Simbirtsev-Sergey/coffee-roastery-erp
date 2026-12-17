package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.procurement.ApplicablePrice;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderRequest;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderState;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.catalog.CatalogStorage;
import leti.coffeeroasteryerp.storage.purchaseorder.PurchaseOrderStorage;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PurchaseOrderService {
    private static final int PAGE_SIZE = 20;

    private final PurchaseOrderStorage orderStorage;
    private final CatalogStorage catalogStorage;

    public PurchaseOrderService(final PurchaseOrderStorage orderStorage, final CatalogStorage catalogStorage) {
        this.orderStorage = orderStorage;
        this.catalogStorage = catalogStorage;
    }

    public Catalog getOrderOptions() {
        return catalogStorage.findPurchaseOptions();
    }

    @Transactional(rollbackFor = BadRequestException.class)
    public long createOrder(final PurchaseOrderRequest request, final long createdBy) throws BadRequestException {
        long orderId = orderStorage.insert(request.supplierId(), request.plannedDeliveryDate(), createdBy)
                .orElseThrow(PurchaseOrderService::invalidSupplier);
        saveLines(orderId, request.lines());
        log.info("Создан заказ поставщику №{}, пользователь №{}", orderId, createdBy);
        return orderId;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PurchaseOrderDto.Page getOrders(final int page) {
        long offset = (page - 1L) * PAGE_SIZE;
        return new PurchaseOrderDto.Page(orderStorage.findOrders(PAGE_SIZE, offset), orderStorage.countOrders(), PAGE_SIZE);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PurchaseOrderDto.Details getOrder(final long orderId) {
        PurchaseOrderDto order = orderStorage.findOrder(orderId).orElseThrow(() -> orderNotFound(orderId));
        return new PurchaseOrderDto.Details(order, orderStorage.findLines(orderId));
    }

    @Transactional(rollbackFor = BadRequestException.class)
    public void updateOrder(final long orderId, final PurchaseOrderRequest request) throws BadRequestException {
        PurchaseOrderState state = orderStorage.findStateForUpdate(orderId)
                .orElseThrow(() -> orderNotFound(orderId));
        if (!"CREATED".equals(state.status())) {
            throw new ConflictException("Редактировать можно только заказ со статусом «Создан»");
        }
        if (!orderStorage.updateHeader(orderId, request.supplierId(), request.plannedDeliveryDate())) {
            throw invalidSupplier();
        }
        orderStorage.deleteLines(orderId);
        saveLines(orderId, request.lines());
        log.info("Изменён заказ поставщику №{}", orderId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void sendOrder(final long orderId) {
        PurchaseOrderState state = orderStorage.findStateForUpdate(orderId)
                .orElseThrow(() -> orderNotFound(orderId));
        if ("SENT".equals(state.status())) {
            return;
        }
        if (!"CREATED".equals(state.status())) {
            throw new ConflictException("Отправить можно только заказ со статусом «Создан»");
        }
        if (state.plannedDeliveryDate() == null) {
            throw new ConflictException("Укажите плановую дату поставки");
        }

        List<ApplicablePrice> prices = orderStorage.findApplicablePrices(orderId);
        if (prices.isEmpty()) {
            throw new ConflictException("Добавьте хотя бы одну позицию заказа");
        }
        String itemsWithoutPrice = prices.stream().filter(price -> price.unitPrice() == null)
                .map(ApplicablePrice::itemName).collect(Collectors.joining(", "));
        if (!itemsWithoutPrice.isEmpty()) {
            throw new ConflictException("Нет закупочной цены на дату заказа для позиций: " + itemsWithoutPrice);
        }

        orderStorage.fixPrices(orderId, prices);
        orderStorage.markSent(orderId);
        log.info("Заказ поставщику №{} отправлен, цены зафиксированы", orderId);
    }

    private void saveLines(final long orderId, final List<PurchaseOrderRequest.Line> lines) throws BadRequestException {
        Set<Long> itemIds = new HashSet<>();
        for (PurchaseOrderRequest.Line line : lines) {
            if (!itemIds.add(line.itemId())) {
                throw new BadRequestException("Каждую позицию можно добавить в заказ один раз");
            }
            if (!orderStorage.insertLine(orderId, line.itemId(), line.quantity())) {
                throw new BadRequestException("Для закупки доступны только зелёный кофе и упаковочные материалы");
            }
        }
    }

    private static NotFoundException orderNotFound(final long orderId) {
        return new NotFoundException("Заказ №" + orderId + " не найден");
    }

    private static BadRequestException invalidSupplier() {
        return new BadRequestException("Выберите поставщика из справочника контрагентов");
    }
}
