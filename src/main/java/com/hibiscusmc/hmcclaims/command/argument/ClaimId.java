package com.hibiscusmc.hmcclaims.command.argument;

import team.hypox.command.core.annotation.Qualifier;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@link String} command argument as a claim id or id prefix, handed over as typed and
 * resolved by the command through {@link com.hibiscusmc.hmcclaims.claim.ClaimLoader#findClaim}.
 */
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface ClaimId {
}