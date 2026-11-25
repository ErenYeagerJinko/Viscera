package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing balance updates for game content definitions
 * (hosts, enemies, relics) per GDD §8.6 and plan.md §2.4.5.
 */
public class ContentUpdateDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The name of the content entry. */
    private String name;
    /** Base life. */
    private int baseHp;
    /** Ability cooldown, in moves. */
    private int cooldown;
    /** Chance to hit, 0 to 1. */
    private double accuracy;
    /** Cost. */
    private int cost;

    /**
     * Creates an empty ContentUpdateDto, for JSON.
     */
    public ContentUpdateDto() {
    }

    /**
     * Creates a ContentUpdateDto.
     *
     * @param name the name of the content entry
     * @param baseHp base life
     * @param cooldown ability cooldown, in moves
     * @param accuracy chance to hit, 0 to 1
     * @param cost cost
     */
    public ContentUpdateDto(String name, int baseHp, int cooldown, double accuracy, int cost) {
        this.name = name;
        this.baseHp = baseHp;
        this.cooldown = cooldown;
        this.accuracy = accuracy;
        this.cost = cost;
    }

    /**
     * The name of the content entry.
     *
     * @return the name of the content entry
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the name of the content entry.
     *
     * @param name the name of the content entry
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Base life.
     *
     * @return base life
     */
    public int getBaseHp() {
        return baseHp;
    }

    /**
     * Sets base life.
     *
     * @param baseHp base life
     */
    public void setBaseHp(int baseHp) {
        this.baseHp = baseHp;
    }

    /**
     * Ability cooldown, in moves.
     *
     * @return ability cooldown, in moves
     */
    public int getCooldown() {
        return cooldown;
    }

    /**
     * Sets ability cooldown, in moves.
     *
     * @param cooldown ability cooldown, in moves
     */
    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    /**
     * Chance to hit, 0 to 1.
     *
     * @return chance to hit, 0 to 1
     */
    public double getAccuracy() {
        return accuracy;
    }

    /**
     * Sets chance to hit, 0 to 1.
     *
     * @param accuracy chance to hit, 0 to 1
     */
    public void setAccuracy(double accuracy) {
        this.accuracy = accuracy;
    }

    /**
     * Cost.
     *
     * @return cost
     */
    public int getCost() {
        return cost;
    }

    /**
     * Sets cost.
     *
     * @param cost cost
     */
    public void setCost(int cost) {
        this.cost = cost;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContentUpdateDto that = (ContentUpdateDto) o;
        return baseHp == that.baseHp &&
                cooldown == that.cooldown &&
                Double.compare(that.accuracy, accuracy) == 0 &&
                cost == that.cost &&
                Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, baseHp, cooldown, accuracy, cost);
    }

    @Override
    public String toString() {
        return "ContentUpdateDto{" +
                "name='" + name + '\'' +
                ", baseHp=" + baseHp +
                ", cooldown=" + cooldown +
                ", accuracy=" + accuracy +
                ", cost=" + cost +
                '}';
    }
}
