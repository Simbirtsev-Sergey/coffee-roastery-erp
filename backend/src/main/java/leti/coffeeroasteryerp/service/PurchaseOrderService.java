package leti.coffeeroasteryerp.service;

import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderRequest;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import leti.coffeeroasteryerp.storage.PurchaseOrderStorage;
import org.apache.coyote.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PurchaseOrderService {
    private static final int PAGE_SIZE = 20;

    private final PurchaseOrderStorage orderStorage;

    public PurchaseOrderService(final PurchaseOrderStorage orderStorage) {
        this.orderStorage = orderStorage;
    }

    @Transactional(rollbackFor = BadRequestException.class)
    public long createOrder(final PurchaseOrderRequest request, final long createdBy) throws BadRequestException {
        long orderId = orderStorage.insert(request.supplierId(), request.plannedDeliveryDate(), createdBy)
                .orElseThrow(PurchaseOrderService::invalidSupplier);
        saveLines(orderId, request.lines());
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
        String status = orderStorage.findStatusForUpdate(orderId).orElseThrow(() -> orderNotFound(orderId));
        if (!"CREATED".equals(status)) {
            throw new ConflictException("Редактировать можно только заказ со статусом «Создан»");
        }
        if (!orderStorage.updateHeader(orderId, request.supplierId(), request.plannedDeliveryDate())) {
            throw invalidSupplier();
        }
        orderStorage.deleteLines(orderId);
        saveLines(orderId, request.lines());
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
