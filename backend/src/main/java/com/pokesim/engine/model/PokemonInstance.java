package com.pokesim.engine.model;

import java.util.List;

public class PokemonInstance {
    private final String speciesId;
    private final String name;
    private final int level;
    private final List<PokemonType> types;
    private final StatBlock stats;
    private final int maxHp;
    private int currentHp;
    private StatusCondition status;
    private int sleepTurns;
    private int toxicCounter;
    private int confusionTurns;
    private boolean flinched;
    private boolean mustRecharge;
    private Integer chargingMoveIndex;
    private String semiInvulnerable;
    private final StatStages stages;
    private final List<MoveSlot> moves;

    public PokemonInstance(
            String speciesId,
            String name,
            int level,
            List<PokemonType> types,
            StatBlock stats,
            List<MoveSlot> moves
    ) {
        this.speciesId = speciesId;
        this.name = name;
        this.level = level;
        this.types = List.copyOf(types);
        this.stats = stats;
        this.maxHp = stats.hp();
        this.currentHp = stats.hp();
        this.status = StatusCondition.NONE;
        this.stages = new StatStages();
        this.moves = List.copyOf(moves);
    }

    public String getSpeciesId() {
        return speciesId;
    }

    public String getName() {
        return name;
    }

    public int getLevel() {
        return level;
    }

    public List<PokemonType> getTypes() {
        return types;
    }

    public StatBlock getStats() {
        return stats;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public void applyDamage(int damage) {
        this.currentHp = Math.max(0, this.currentHp - Math.max(0, damage));
    }

    public int heal(int amount) {
        int before = this.currentHp;
        this.currentHp = Math.min(this.maxHp, this.currentHp + Math.max(0, amount));
        return this.currentHp - before;
    }

    public boolean isFainted() {
        return currentHp <= 0;
    }

    public StatusCondition getStatus() {
        return status;
    }

    public void setStatus(StatusCondition status) {
        this.status = status;
        if (status == StatusCondition.NONE) {
            this.sleepTurns = 0;
            this.toxicCounter = 0;
        } else if (status == StatusCondition.BADLY_POISONED) {
            this.toxicCounter = 1;
        }
    }

    public int getSleepTurns() {
        return sleepTurns;
    }

    public void setSleepTurns(int sleepTurns) {
        this.sleepTurns = Math.max(0, sleepTurns);
    }

    public int getToxicCounter() {
        return toxicCounter;
    }

    public void incrementToxicCounter() {
        this.toxicCounter = Math.min(15, this.toxicCounter + 1);
    }

    public int getConfusionTurns() {
        return confusionTurns;
    }

    public void setConfusionTurns(int confusionTurns) {
        this.confusionTurns = Math.max(0, confusionTurns);
    }

    public boolean isConfused() {
        return confusionTurns > 0;
    }

    public boolean isFlinched() {
        return flinched;
    }

    public void setFlinched(boolean flinched) {
        this.flinched = flinched;
    }

    public boolean isMustRecharge() {
        return mustRecharge;
    }

    public void setMustRecharge(boolean mustRecharge) {
        this.mustRecharge = mustRecharge;
    }

    public Integer getChargingMoveIndex() {
        return chargingMoveIndex;
    }

    public void setChargingMoveIndex(Integer chargingMoveIndex) {
        this.chargingMoveIndex = chargingMoveIndex;
    }

    public String getSemiInvulnerable() {
        return semiInvulnerable;
    }

    public void setSemiInvulnerable(String semiInvulnerable) {
        this.semiInvulnerable = semiInvulnerable;
    }

    public StatStages getStages() {
        return stages;
    }

    public List<MoveSlot> getMoves() {
        return moves;
    }

    public boolean hasType(PokemonType type) {
        return types.contains(type);
    }

    public void clearVolatilesOnSwitchOut() {
        this.stages.reset();
        this.confusionTurns = 0;
        this.flinched = false;
        this.mustRecharge = false;
        this.chargingMoveIndex = null;
        this.semiInvulnerable = null;
        if (this.status == StatusCondition.BADLY_POISONED) {
            this.toxicCounter = 1;
        }
    }
}
