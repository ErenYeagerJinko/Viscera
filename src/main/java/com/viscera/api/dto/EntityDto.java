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

    /** The character's id. */
    private String id;
    /** The character's type, for example Guard or Crawler. */
    private String type; // PARASITE, HOST, ENEMY
    /** The column. */
    private int x;
    /** The row. */
    private int y;
    /** Current life. */
    private int hp;
    /** Maximum life. */
    private int maxHp;
    /** Whether this enemy has announced what it will do next. */
    private boolean isTelegraphed;
    /** What the enemy announced, ATTACK or MOVE, or null. */
    private String telegraphType;
    /** The column this enemy will attack next turn, or -1. */
    private int attackX = -1;
    /** The row this enemy will attack next turn, or -1. */
    private int attackY = -1;
    /** The column this enemy will step to next turn, or -1. */
    private int nextX = -1;
    /** The row this enemy will step to next turn, or -1. */
    private int nextY = -1;
    /** Simple entity state: IDLE, MOVE, ATTACK, ABILITY. */
    private String state = "IDLE";

    /**
     * Creates an empty EntityDto, for JSON.
     */
    public EntityDto() {
    }

    /**
     * Creates a EntityDto.
     *
     * @param id the character's id
     * @param type the character's type, for example Guard or Crawler
     * @param x the column
     * @param y the row
     * @param hp current life
     * @param maxHp maximum life
     */
    public EntityDto(String id, String type, int x, int y, int hp, int maxHp) {
        this(id, type, x, y, hp, maxHp, false, null);
    }

    /**
     * Creates a EntityDto.
     *
     * @param id the character's id
     * @param type the character's type, for example Guard or Crawler
     * @param x the column
     * @param y the row
     * @param hp current life
     * @param maxHp maximum life
     * @param isTelegraphed whether this enemy has announced what it will do next
     * @param telegraphType what the enemy announced, ATTACK or MOVE, or null
     */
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

    /**
     * The character's id.
     *
     * @return the character's id
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the character's id.
     *
     * @param id the character's id
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * The character's type, for example Guard or Crawler.
     *
     * @return the character's type, for example Guard or Crawler
     */
    public String getType() {
        return type;
    }

    /**
     * Sets the character's type, for example Guard or Crawler.
     *
     * @param type the character's type, for example Guard or Crawler
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * The column.
     *
     * @return the column
     */
    public int getX() {
        return x;
    }

    /**
     * Sets the column.
     *
     * @param x the column
     */
    public void setX(int x) {
        this.x = x;
    }

    /**
     * The row.
     *
     * @return the row
     */
    public int getY() {
        return y;
    }

    /**
     * Sets the row.
     *
     * @param y the row
     */
    public void setY(int y) {
        this.y = y;
    }

    /**
     * Current life.
     *
     * @return current life
     */
    public int getHp() {
        return hp;
    }

    /**
     * Sets current life.
     *
     * @param hp current life
     */
    public void setHp(int hp) {
        this.hp = hp;
    }

    /**
     * Maximum life.
     *
     * @return maximum life
     */
    public int getMaxHp() {
        return maxHp;
    }

    /**
     * Sets maximum life.
     *
     * @param maxHp maximum life
     */
    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }

    /**
     * Whether this enemy has announced what it will do next.
     *
     * @return whether this enemy has announced what it will do next
     */
    public boolean isTelegraphed() {
        return isTelegraphed;
    }

    /**
     * Sets whether this enemy has announced what it will do next.
     *
     * @param telegraphed whether this enemy has announced what it will do next
     */
    public void setTelegraphed(boolean telegraphed) {
        isTelegraphed = telegraphed;
    }

    /**
     * What the enemy announced, ATTACK or MOVE, or null.
     *
     * @return what the enemy announced, ATTACK or MOVE, or null
     */
    public String getTelegraphType() {
        return telegraphType;
    }

    /**
     * Sets what the enemy announced, ATTACK or MOVE, or null.
     *
     * @param telegraphType what the enemy announced, ATTACK or MOVE, or null
     */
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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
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
