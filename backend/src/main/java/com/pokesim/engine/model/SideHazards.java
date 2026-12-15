package com.pokesim.engine.model;

public class SideHazards {
    private boolean stealthRock;
    private int spikesLayers;
    private int toxicSpikesLayers;
    private boolean stickyWeb;

    public boolean hasStealthRock() {
        return stealthRock;
    }

    public int getSpikesLayers() {
        return spikesLayers;
    }

    public int getToxicSpikesLayers() {
        return toxicSpikesLayers;
    }

    public boolean hasStickyWeb() {
        return stickyWeb;
    }

    public boolean hasAny() {
        return stealthRock || spikesLayers > 0 || toxicSpikesLayers > 0 || stickyWeb;
    }

    public int addHazard(HazardType type) {
        return switch (type) {
            case STEALTH_ROCK -> {
                if (stealthRock) yield -1;
                stealthRock = true;
                yield 1;
            }
            case SPIKES -> {
                if (spikesLayers >= 3) yield -1;
                spikesLayers++;
                yield spikesLayers;
            }
            case TOXIC_SPIKES -> {
                if (toxicSpikesLayers >= 2) yield -1;
                toxicSpikesLayers++;
                yield toxicSpikesLayers;
            }
            case STICKY_WEB -> {
                if (stickyWeb) yield -1;
                stickyWeb = true;
                yield 1;
            }
        };
    }

    public void clearToxicSpikes() {
        this.toxicSpikesLayers = 0;
    }

    public void clearAll() {
        this.stealthRock = false;
        this.spikesLayers = 0;
        this.toxicSpikesLayers = 0;
        this.stickyWeb = false;
    }
}
