package proof.service;

import proof.model.User;
import proof.role.RoleType;

/** Role checks used by the services: a screen being hidden is not enough, the service must refuse too. */
public final class Access {

    private Access() {
        // utility class, no instances
    }

    public static void require(User actor, RoleType... allowed) {
        if (actor != null) {
            for (RoleType type : allowed) {
                if (actor.getRoleType() == type) {
                    return;
                }
            }
        }
        throw new BusinessRuleException("Your account is not allowed to do that.");
    }
}
