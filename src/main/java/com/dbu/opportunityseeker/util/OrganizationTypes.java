package com.dbu.opportunityseeker.util;

import com.dbu.opportunityseeker.domain.enums.AccountType;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.User;

import java.util.EnumSet;
import java.util.Set;

/** Organization accounts only see partnership, event, grant and research records. */
public final class OrganizationTypes {

    private static final Set<OpportunityType> ALLOWED = EnumSet.of(
            OpportunityType.PARTNERSHIP,
            OpportunityType.EVENT,
            OpportunityType.GRANT,
            OpportunityType.RESEARCH);

    private OrganizationTypes() {
    }

    public static boolean isOrganization(User user) {
        return user != null && user.getAccountType() == AccountType.ORGANIZATION;
    }

    public static Set<OpportunityType> allowed() {
        return ALLOWED;
    }

    public static boolean allows(User user, OpportunityType type) {
        return !isOrganization(user) || ALLOWED.contains(type);
    }
}
