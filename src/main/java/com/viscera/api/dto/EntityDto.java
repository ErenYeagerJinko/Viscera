package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing visible actors (parasite, host, enemies) on the floor
 * per GDD §8.6 and plan.md §3.1.3.
 */
public class EntityDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String id;
    private String type; // PARASITE, HOST, ENEMY
    private int x;
    private int y;
    private int hp;
    private int maxHp;
    private boolean isTelegraphed;
    private String telegraphType;
    private int attackX = -1;
    private int attackY = -1;
    private int nextX = -1;
    private int nextY = -1;

    public EntityDto() {
    }

    public EntityDto(String id, String type, int x, int y, int hp, int maxHp) {
        this(id, type, x, y, hp, maxHp, false, null);
    }

    public EntityDto(String id, String type, int x, int y, int hp, int maxHp, boolean isTelegraphed, String telegraphType) {
        this.id = id;
        this.type = type;
        this.x = x;
        this.y = y;
        this.hp = hp;
        this.maxHp = maxHp;
        this.isTelegraphed = isTelegraphed;
        this.telegraphType = telegraphType;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }

    public boolean isTelegraphed() {
        return isTelegraphed;
    }

    public void setTelegraphed(boolean telegraphed) {
        isTelegraphed = telegraphed;
    }

    public String getTelegraphType() {
        return telegraphType;
    }

    public void setTelegraphType(String telegraphType) {
        this.telegraphType = telegraphType;
    }

    /** Column of the tile this enemy will attack next turn, or -1 when it isn't about to attack.
     * @return column, or -1 */
    public int getAttackX() {
        return attackX;
    }

    /** Sets the attacked tile's column.
     * @param attackX column, or -1 */
    public void setAttackX(int attackX) {
        this.attackX = attackX;
    }

    /** Row of the tile this enemy will attack next turn, or -1.
     * @return row, or -1 */
    public int getAttackY() {
        return attackY;
    }

    /** Sets the attacked tile's row.
     * @param attackY row, or -1 */
    public void setAttackY(int attackY) {
        this.attackY = attackY;
    }

    /** Column this enemy will step to next turn, or -1 when it isn't moving.
     * @return column, or -1 */
    public int getNextX() {
        return nextX;
    }

    /** Sets the next step's column.
     * @param nextX column, or -1 */
    public void setNextX(int nextX) {
        this.nextX = nextX;
    }

    /** Row this enemy will step to next turn, or -1.
     * @return row, or -1 */
    public int getNextY() {
        return nextY;
    }

    /** Sets the next step's row.
     * @param nextY row, or -1 */
    public void setNextY(int nextY) {
        this.nextY = nextY;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EntityDto entityDto = (EntityDto) o;
        return x == entityDto.x &&
                y == entityDto.y &&
                hp == entityDto.hp &&
                maxHp == entityDto.maxHp &&
                isTelegraphed == entityDto.isTelegraphed &&
                attackX == entityDto.attackX && attackY == entityDto.attackY &&
                nextX == entityDto.nextX && nextY == entityDto.nextY &&
                Objects.equals(id, entityDto.id) &&
                Objects.equals(type, entityDto.type) &&
                Objects.equals(telegraphType, entityDto.telegraphType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, x, y, hp, maxHp, isTelegraphed, telegraphType, attackX, attackY, nextX, nextY);
    }

    @Override
    public String toString() {
        return "EntityDto{" +
                "id='" + id + '\'' +
                ", type='" + type + '\'' +
                ", x=" + x +
                ", y=" + y +
                ", hp=" + hp +
                ", maxHp=" + maxHp +
                ", isTelegraphed=" + isTelegraphed +
                ", telegraphType='" + telegraphType + '\'' +
                '}';
    }
}
