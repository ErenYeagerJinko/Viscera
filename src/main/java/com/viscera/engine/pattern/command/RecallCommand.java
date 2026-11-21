package com.viscera.engine.pattern.command;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Section;

import java.io.Serial;
import java.util.Objects;
import java.util.Optional;

/**
 * Command representing Memory Recall: spends 1 of 2 available floor recalls
 * to temporarily reveal the true section map layout for 2 seconds.
 */
public class RecallCommand implements Command {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String COMMAND_NAME = "RECALL";
    public static final float RECALL_DURATION_SECONDS = 2.0f;

    private final int targetSectionIndex;

    public RecallCommand() {
        this(-1);
    }

    public RecallCommand(int targetSectionIndex) {
        this.targetSectionIndex = targetSectionIndex;
    }

    public int getTargetSectionIndex() {
        return targetSectionIndex;
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        if (!Command.super.isValid(board, parasite, state)) {
            return false;
        }
        return state.getRecallsRemaining() > 0;
    }

    @Override
    public boolean execute(GameBoard board, Parasite parasite, RunState state) {
        if (!isValid(board, parasite, state)) {
            return false;
        }

        boolean spent = state.useRecall();
        if (!spent) {
            return false;
        }

        Floor floor = board.getCurrentFloor();
        if (floor != null) {
            Optional<Section> targetSection = Optional.empty();
            if (targetSectionIndex >= 0) {
                targetSection = floor.getSections().stream()
                        .filter(s -> s.getSectionIndex() == targetSectionIndex)
                        .findFirst();
            } else {
                Position playerPos = parasite.getPosition();
                targetSection = floor.getSectionForPosition(playerPos);
                if (targetSection.isEmpty() && !floor.getSections().isEmpty()) {
                    targetSection = Optional.of(floor.getSections().getFirst());
                }
            }

            targetSection.ifPresent(section -> {
                section.setPreviewDurationSeconds(RECALL_DURATION_SECONDS);
                section.setPreviewExpired(false);
            });
        }

        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RecallCommand that = (RecallCommand) o;
        return targetSectionIndex == that.targetSectionIndex;
    }

    @Override
    public int hashCode() {
        return Objects.hash(COMMAND_NAME, targetSectionIndex);
    }

    @Override
    public String toString() {
        return "RecallCommand{targetSectionIndex=" + targetSectionIndex + "}";
    }
}
