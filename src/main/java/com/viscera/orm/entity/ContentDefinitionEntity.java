package com.viscera.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing a game content definition per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Stores seeded balance metrics for hosts, enemies, and relics in the
 * {@code content_definition} table.</p>
 */
@Entity
@Table(name = "content_definition")
public class ContentDefinitionEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "content_id", nullable = false, length = 64)
    private String contentId;

    @Column(name = "entity_type", nullable = false, length = 32)
    private String entityType;

    @Column(name = "name", nullable = false, unique = true, length = 64)
    private String name;

    @Column(name = "base_hp", nullable = false)
    private int baseHp;

    @Column(name = "cooldown", nullable = false)
    private int cooldown;

    @Column(name = "accuracy", nullable = false)
    private double accuracy;

    @Column(name = "cost", nullable = false)
    private int cost;

    /**
     * Default constructor required by JPA specification.
     */
    public ContentDefinitionEntity() {
    }

    /**
     * Constructs a ContentDefinitionEntity with specified parameters.
     *
     * @param contentId unique content identifier
     * @param entityType classification (HOST, ENEMY, RELIC)
     * @param name unique in-game name
     * @param baseHp starting/maximum hit points
     * @param cooldown ability cooldown in turns
     * @param accuracy hit probability [0.0 - 1.0]
     * @param cost biomass or procurement cost
     */
    public ContentDefinitionEntity(String contentId, String entityType, String name, int baseHp, int cooldown, double accuracy, int cost) {
        this.contentId = contentId;
        this.entityType = entityType;
        this.name = name;
        this.baseHp = baseHp;
        this.cooldown = cooldown;
        this.accuracy = accuracy;
        this.cost = cost;
    }

    public String getContentId() {
        return contentId;
    }

    public void setContentId(String contentId) {
        this.contentId = contentId;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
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
        ContentDefinitionEntity that = (ContentDefinitionEntity) o;
        return Objects.equals(contentId, that.contentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contentId);
    }

    @Override
    public String toString() {
        return "ContentDefinitionEntity{" +
                "contentId='" + contentId + '\'' +
                ", entityType='" + entityType + '\'' +
                ", name='" + name + '\'' +
                ", baseHp=" + baseHp +
                ", cooldown=" + cooldown +
                ", accuracy=" + accuracy +
                ", cost=" + cost +
                '}';
    }
}
