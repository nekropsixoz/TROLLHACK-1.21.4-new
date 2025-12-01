package antidaunleak.api;

public class UserProfile {
    private static final UserProfile INSTANCE = new UserProfile();
    
    private UserProfile() {
        // Private constructor for singleton
    }
    
    public static UserProfile getInstance() {
        return INSTANCE;
    }
    
    public String profile(String key) {
        // Return dummy values for now
        switch (key) {
            case "username":
                return "Player";
            case "rank":
                return "User";
            case "uuid":
                return "00000000-0000-0000-0000-000000000000";
            default:
                return "unknown";
        }
    }
    
    public boolean hasPermission(String permission) {
        // Dummy implementation
        return true;
    }
    
    public boolean isPremium() {
        // Dummy implementation
        return true;
    }
}