package org.team7525.subsystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** A subsystem that manages its own state transitions through registered triggers. */
public abstract class RogueSubsystem<StateType extends Enum<StateType> & SubsystemStates>
        extends ManagedSubsystem<StateType> {

    private final Map<StateType, List<Trigger<StateType>>> triggerMap = new HashMap<>();
    private final List<RunnableTrigger> runnableTriggerList = new ArrayList<>();

    public RogueSubsystem(String subsystemName, StateType defaultState) {
        super(subsystemName, defaultState);
    }

    @Override
    public void periodic() {
        checkTriggers();
        super.periodic();
        checkRunnableTriggers();
    }

    /**
     * Register a state transition evaluated while the subsystem is in {@code startState}. The first
     * matching transition in registration order is applied in each periodic cycle.
     */
    protected final void addTrigger(
            StateType startState, StateType endState, BooleanSupplier condition) {
        Objects.requireNonNull(startState, "startState");
        Objects.requireNonNull(endState, "endState");
        Objects.requireNonNull(condition, "condition");
        triggerMap
                .computeIfAbsent(startState, ignored -> new ArrayList<>())
                .add(new Trigger<>(condition, endState));
    }

    /** Register a condition and action evaluated every periodic cycle, independent of state. */
    protected final void addRunnableTrigger(Runnable runnable, BooleanSupplier check) {
        runnableTriggerList.add(
                new RunnableTrigger(
                        Objects.requireNonNull(check, "check"),
                        Objects.requireNonNull(runnable, "runnable")));
    }

    private void checkTriggers() {
        List<Trigger<StateType>> triggers = triggerMap.get(getState());
        if (triggers == null) return;

        for (Trigger<StateType> trigger : triggers) {
            if (trigger.isTriggered()) {
                setState(trigger.getResultState());
                return;
            }
        }
    }

    private void checkRunnableTriggers() {
        for (RunnableTrigger trigger : runnableTriggerList) {
            if (trigger.isTriggered()) {
                trigger.run();
            }
        }
    }
}
