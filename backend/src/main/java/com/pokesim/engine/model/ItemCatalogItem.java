package com.pokesim.engine.model;

public record ItemCatalogItem(
        String id,
        String name,
        String description,
        boolean consumable
) {
}
