package leti.coffeeroasteryerp.dto.catalog;

import leti.coffeeroasteryerp.dto.catalog.Catalog.CounterpartyKind;
import leti.coffeeroasteryerp.dto.catalog.Catalog.PartyType;

public record Counterparty(long id, String name, PartyType partyType, CounterpartyKind kind) {}
