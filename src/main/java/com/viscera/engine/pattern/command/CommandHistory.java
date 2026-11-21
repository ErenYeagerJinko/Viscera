package com.viscera.engine.pattern.command;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Historical log of executed Command pattern objects.
 * Enables exact deterministic replay verification, undo/inspection,
 * and run serialization for server-side validation.
 */
public class CommandHistory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final List<Command> recordedCommands;

    public CommandHistory() {
        this.recordedCommands = new ArrayList<>();
    }

    public CommandHistory(List<Command> initialCommands) {
        this.recordedCommands = (initialCommands != null)
                ? new ArrayList<>(initialCommands)
                : new ArrayList<>();
    }

    public void record(Command command) {
        if (command != null) {
            recordedCommands.add(command);
        }
    }

    public List<Command> getRecordedCommands() {
        return Collections.unmodifiableList(recordedCommands);
    }

    public int size() {
        return recordedCommands.size();
    }

    public boolean isEmpty() {
        return recordedCommands.isEmpty();
    }

    public Command get(int index) {
        if (index < 0 || index >= recordedCommands.size()) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for size " + recordedCommands.size());
        }
        return recordedCommands.get(index);
    }

    public Optional<Command> getLastCommand() {
        if (recordedCommands.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(recordedCommands.get(recordedCommands.size() - 1));
    }

    public void clear() {
        recordedCommands.clear();
    }

    /**
     * Sequentially executes all recorded commands against the provided game state.
     *
     * @param board    active game board
     * @param parasite controlling parasite
     * @param state    active run state
     * @return true if all recorded commands executed successfully
     */
    public boolean replay(GameBoard board, Parasite parasite, RunState state) {
        for (Command command : recordedCommands) {
            if (!command.execute(board, parasite, state)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CommandHistory that = (CommandHistory) o;
        return Objects.equals(recordedCommands, that.recordedCommands);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recordedCommands);
    }

    @Override
    public String toString() {
        return "CommandHistory{recordedCommandsCount=" + recordedCommands.size() + "}";
    }
}
