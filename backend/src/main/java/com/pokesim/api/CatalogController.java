package com.pokesim.api;

import com.pokesim.catalog.CatalogService;
import com.pokesim.engine.model.AbilityCatalogItem;
import com.pokesim.engine.model.ItemCatalogItem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/starters")
    public List<CatalogService.StarterCatalogDTO> getStarters() {
        return catalogService.getStarters();
    }

    @GetMapping("/pokemon")
    public List<CatalogService.StarterCatalogDTO> getAllPokemon(@RequestParam(required = false) Integer gen) {
        return catalogService.getAllPokemon(gen);
    }

    @GetMapping("/abilities")
    public List<AbilityCatalogItem> getAllAbilities() {
        return catalogService.getAllAbilities();
    }

    @GetMapping("/items")
    public List<ItemCatalogItem> getAllItems() {
        return catalogService.getAllItems();
    }
}
