package com.viscera.engine.model;

import java.io.Serial;

public class CrawlerEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 10;
    public static final int BASE_POWER = 3;
    public static final int BASE_DETECTION_RADIUS = 3;
    public static final int BUDGET_COST = 25;

    private Direction patrolDirection;

    public CrawlerEnemy(Position pos) {
        this("crawler_" + System.identityHashCode(pos), pos);
    }

    public CrawlerEnemy(String id, Position pos) {
        this(id, pos, Direction.RIGHT);
    }

    public CrawlerEnemy(String id, Position pos, Direction initialPatrol) {
        super(id, "Crawler", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
        this.patrolDirection = (initialPatrol != null && initialPatrol != Direction.NONE)
                ? initialPatrol : Direction.RIGHT;
    }

    public Direction getPatrolDirection() {
        return patrolDirection;
    }

    public void setPatrolDirection(Direction patrolDirection) {
        if (patrolDirection != null && patrolDirection != Direction.NONE) {
            this.patrolDirection = patrolDirection;
        }
    }

    public void reversePatrolDirection() {
        this.patrolDirection = this.patrolDirection.opposite();
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        // GDD §4.2: Patrols 1 tile/turn; when alerted chases at half-speed (moves every 2nd player move)
        if (!alerted) {
            return true;
        }
        return turnCount % 2 == 0;
    }
}
