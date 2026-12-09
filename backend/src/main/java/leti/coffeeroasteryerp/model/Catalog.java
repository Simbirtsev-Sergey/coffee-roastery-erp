package leti.coffeeroasteryerp.model;

import java.util.List;

public record Catalog(List<Counterparty> counterparties, List<Item> items) {
    public enum PartyType { INDIVIDUAL, LEGAL_ENTITY }

    public enum CounterpartyKind { BUYER, SUPPLIER }

    public enum ItemCategory { GREEN_COFFEE, ROASTED_COFFEE, PACKAGING, FINISHED_GOODS }

    public record Counterparty(long id, String name, PartyType partyType, CounterpartyKind kind) {}

    public record Item(long id, String name, ItemCategory category, String unit) {}
}
