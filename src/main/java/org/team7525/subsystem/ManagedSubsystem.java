package org.team7525.subsystem;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import org.littletonrobotics.junction.Logger;
import org.team7525.subsystem.annotations.StateAction;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.hardware.hal.SimDevice.Direction;
import org.wpilib.system.Timer;

/** A subsystem whose state is controlled externally. */
public abstract class ManagedSubsystem<StateType extends Enum<StateType> & SubsystemStates>
        implements Mechanism {
    protected StateType state = null;
    private final Timer stateTimer = new Timer();
    private final String subsystemName;
    private volatile Map<StateType, Runnable> stateActions;

    public ManagedSubsystem(String subsystemName, StateType defaultState) {
        if (defaultState == null) {
            throw new IllegalArgumentException("Default state cannot be null");
        } else if (subsystemName == null || subsystemName.isBlank()) {
            throw new IllegalArgumentException("Subsystem name cannot be null or blank");
        }
        this.subsystemName = subsystemName;
        this.state = defaultState;
        stateTimer.start();
    }

    // State operation
    public void periodic() {
        Logger.recordOutput(subsystemName + "/state", state.getStateString());
        Logger.recordOutput(subsystemName + "/stateTime", getStateTime());
    }

    public void afterPeriodic() {
        runCurrentStateAction();
    }

    /** Fallback behavior for states without an annotated state action. */
    protected void runDefaultState() {}

    /** Called AFTER the subsystem is set to a new state. Override to implement functionality */
    protected void stateInit() {}

    /** Called BEFORE the subsystem is set to a new state. Override to implement functionality */
    protected void stateExit() {}

    // Other utilities
    public StateType getState() {
        return state;
    }

    public void setState(StateType state) {
        if (state == null) {
            throw new IllegalArgumentException("State cannot be null");
        }
        if (this.state == state) return;

        stateExit();

        this.state = state;
        stateTimer.reset();
        stateInit();
    }

    public String getSubsystemName() {
        return subsystemName;
    }

    /**
     * Gets amount of time the state machine has been in the current state.
     *
     * @return time in seconds.
     */
    protected double getStateTime() {
        return stateTimer.get();
    }

    private void runCurrentStateAction() {
        Runnable action = getStateActions().get(state);
        if (action == null) {
            runDefaultState();
        } else {
            action.run();
        }
    }

    private Map<StateType, Runnable> getStateActions() {
        Map<StateType, Runnable> actions = stateActions;
        if (actions == null) {
            synchronized (this) {
                actions = stateActions;
                if (actions == null) {
                    actions = loadStateActions();
                    stateActions = actions;
                }
            }
        }
        return actions;
    }

    private Map<StateType, Runnable> loadStateActions() {
        Map<StateType, Runnable> actions = new EnumMap<>(state.getDeclaringClass());
        for (Class<?> type = getClass();
                type != null && type != ManagedSubsystem.class;
                type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                StateAction annotation = method.getAnnotation(StateAction.class);
                if (annotation == null) continue;

                if (!Modifier.isPrivate(method.getModifiers())
                        || Modifier.isStatic(method.getModifiers())
                        || method.getParameterCount() != 0
                        || method.getReturnType() != void.class) {
                    throw new IllegalStateException(
                            "@StateAction method must be private, non-static, no-argument, and void: "
                                    + method);
                }

                MethodHandle handle;
                try {
                    handle =
                            MethodHandles.privateLookupIn(type, MethodHandles.lookup())
                                    .unreflect(method)
                                    .bindTo(this);
                } catch (IllegalAccessException exception) {
                    throw new IllegalStateException(
                            "Unable to bind @StateAction method: " + method, exception);
                }

                Runnable action = createAction(handle, method);
                for (String stateName : annotation.value()) {
                    StateType actionState = findState(stateName, method);
                    if (actions.putIfAbsent(actionState, action) != null) {
                        throw new IllegalStateException(
                                "Multiple @StateAction methods declared for state "
                                        + stateName
                                        + " in "
                                        + getClass().getName());
                    }
                }
            }
        }
        return Collections.unmodifiableMap(actions);
    }

    private StateType findState(String stateName, Method method) {
        for (StateType candidate : state.getDeclaringClass().getEnumConstants()) {
            if (candidate.name().equals(stateName)) return candidate;
        }
        throw new IllegalStateException(
                "Unknown state '" + stateName + "' on @StateAction method " + method);
    }

    private Runnable createAction(MethodHandle handle, Method method) {
        return () -> {
            try {
                handle.invokeExact();
            } catch (RuntimeException | Error exception) {
                throw exception;
            } catch (Throwable exception) {
                throw new IllegalStateException(
                        "Failed to invoke @StateAction method: " + method, exception);
            }
        };
    }

    public Command sysIdDynamic(Direction direction) {
        return run(coroutine -> {
                    System.out.println("Please Override Me!");
                })
                .named("Override Warning - SysIdDynamic");
    }

    public Command sysIdQuasistatic(Direction direction) {
        return run(coroutine -> {
                    System.out.println("Please Override Me!");
                })
                .named("Override Warning - SysIdQuasistatic");
    }
}
