package com.pokesim.api;

import com.pokesim.catalog.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public List<CatalogService.StarterCatalogDTO> getAllPokemon() {
        return catalogService.getAllPokemon();
    }
}
