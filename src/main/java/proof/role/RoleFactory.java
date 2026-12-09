package proof.role;

/**
 * Factory pattern: callers ask for a role by type and never use "new" on the subclasses.
 * The login code only knows the Role base class.
 */
public final class RoleFactory {

    private RoleFactory() {
        // utility class, no instances
    }

    public static Role create(RoleType type) {
        if (type == null) {
            throw new IllegalArgumentException("Role type must not be null");
        }
        switch (type) {
            case PLATFORM_ADMIN:
                return new PlatformAdminRole();
            case TRUST_SAFETY_ADMIN:
                return new TrustSafetyAdminRole();
            case BUSINESS_OWNER:
                return new BusinessOwnerRole();
            case STUDENT:
                return new StudentRole();
            default:
                throw new IllegalArgumentException("Unknown role type: " + type);
        }
    }
}
