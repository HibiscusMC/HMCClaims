package com.hibiscusmc.hmcclaims.command.argument;

import team.hypox.command.core.annotation.Qualifier;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A {@link ClaimId} argument that also tab-completes {@code all}.
 */
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface ClaimIdOrAll {
}