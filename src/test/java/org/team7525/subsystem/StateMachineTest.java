package org.team7525.subsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.team7525.subsystem.annotations.StateAction;

class StateMachineTest {
    private enum State implements SubsystemStates {
        IDLE,
        ACTIVE;

        @Override
        public String getStateString() {
            return this.name();
        }
    }

    private static final class TestManagedSubsystem extends ManagedSubsystem<State> {
        private int defaultActionCount;
        private int activeActionCount;

        TestManagedSubsystem() {
            super("test", State.IDLE);
        }

        @Override
        protected void runDefaultState() {
            defaultActionCount++;
        }

        @StateAction("ACTIVE")
        private void runActive() {
            activeActionCount++;
        }
    }

    private static final class TestRogueSubsystem extends RogueSubsystem<State> {
        private int activeActionCount;

        TestRogueSubsystem() {
            super("test", State.IDLE);
            addTrigger(State.IDLE, State.ACTIVE, () -> true);
        }

        @Override
        protected void runDefaultState() {}

        @StateAction("ACTIVE")
        private void runActive() {
            activeActionCount++;
        }
    }

    @Test
    void managedSubsystemRunsDefaultAndStateSpecificActions() {
        TestManagedSubsystem subsystem = new TestManagedSubsystem();

        subsystem.periodic();
        subsystem.afterPeriodic();
        assertEquals(State.IDLE, subsystem.getState());
        assertEquals(1, subsystem.defaultActionCount);
        assertEquals(0, subsystem.activeActionCount);

        subsystem.setState(State.ACTIVE);
        subsystem.periodic();
        subsystem.afterPeriodic();

        assertEquals(1, subsystem.defaultActionCount);
        assertEquals(1, subsystem.activeActionCount);
    }

    @Test
    void rogueSubsystemTransitionsBeforeDispatchingNewStateAction() {
        TestRogueSubsystem subsystem = new TestRogueSubsystem();

        subsystem.periodic();
        subsystem.afterPeriodic();

        assertEquals(State.ACTIVE, subsystem.getState());
        assertEquals(1, subsystem.activeActionCount);
    }

    @Test
    void nullStateIsRejected() {
        TestManagedSubsystem subsystem = new TestManagedSubsystem();

        assertThrows(IllegalArgumentException.class, () -> subsystem.setState(null));
    }
}
