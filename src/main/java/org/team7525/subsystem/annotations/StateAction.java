package org.team7525.subsystem.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Associates a private, no-argument, void subsystem method with one or more enum state names.
 *
 * <p>The state names are validated at compile time by the PioneersLib state-action processor. The
 * method is bound lazily to the subsystem instance and runs instead of {@code runDefaultState()}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface StateAction {
    String[] value();
}
