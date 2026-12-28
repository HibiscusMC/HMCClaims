package com.hibiscusmc.hmcclaims.command.argument;

import team.hypox.command.core.annotation.Qualifier;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@link com.hibiscusmc.hmcclaims.claim.ClaimMember} command argument, matched by
 * name against the banned players of the claim the sender is standing in.
 */
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface BannedMember {
}