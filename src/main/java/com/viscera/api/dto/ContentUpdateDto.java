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

    private String name;
    private int baseHp;
    private int cooldown;
    private double accuracy;
    private int cost;

    public ContentUpdateDto() {
    }

    public ContentUpdateDto(String name, int baseHp, int cooldown, double accuracy, int cost) {
        this.name = name;
        this.baseHp = baseHp;
        this.cooldown = cooldown;
        this.accuracy = accuracy;
        this.cost = cost;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getBaseHp() {
        return baseHp;
    }

    public void setBaseHp(int baseHp) {
        this.baseHp = baseHp;
    }

    public int getCooldown() {
        return cooldown;
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public void setAccuracy(double accuracy) {
        this.accuracy = accuracy;
    }

    public int getCost() {
        return cost;
    }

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
