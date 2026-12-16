package leti.coffeeroasteryerp.dto.catalog;

import java.util.List;

public record Catalog(List<Counterparty> counterparties, List<Item> items) {
    public enum PartyType { INDIVIDUAL, LEGAL_ENTITY }

    public enum CounterpartyKind { BUYER, SUPPLIER }

    public enum ItemCategory { GREEN_COFFEE, ROASTED_COFFEE, PACKAGING, FINISHED_GOODS }
}
