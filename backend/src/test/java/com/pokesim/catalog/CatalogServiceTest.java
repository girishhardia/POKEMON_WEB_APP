package com.pokesim.catalog;

import com.pokesim.engine.model.PokemonInstance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class CatalogServiceTest {

    @Autowired
    private CatalogService catalogService;

    @Test
    void loadsThreeGen1StartersWithFourMovesEach() {
        var starters = catalogService.getStarters();

        assertThat(starters).hasSize(3);
        assertThat(starters).extracting("id").containsExactly("bulbasaur", "charmander", "squirtle");
        assertThat(starters).allSatisfy(s -> assertThat(s.moves()).hasSize(4));
    }

    @Test
    void createsLevel50PokemonInstanceWithCalculatedStats() {
        PokemonInstance bulbasaur = catalogService.createLevel50Instance("bulbasaur");

        assertThat(bulbasaur.getLevel()).isEqualTo(50);
        assertThat(bulbasaur.getMaxHp()).isEqualTo(120);
        assertThat(bulbasaur.getMoves()).hasSize(4);
        assertThat(bulbasaur.getMoves().get(0).getCurrentPp()).isEqualTo(35);
    }

    @Test
    void loadsAll1025Gen1To9PokemonWithFourMovesEach() {
        var all = catalogService.getAllPokemon();

        assertThat(all).hasSize(1025);
        assertThat(all.get(0).id()).isEqualTo("bulbasaur");
        assertThat(all.get(150).id()).isEqualTo("mew");
        assertThat(all.get(1024).id()).isEqualTo("pecharunt");
        assertThat(all).allSatisfy(p -> assertThat(p.moves()).hasSize(4));
    }

    @Test
    void throwsOnUnknownPokemonId() {
        assertThatThrownBy(() -> catalogService.createLevel50Instance("missingno"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
