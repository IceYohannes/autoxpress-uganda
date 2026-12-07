package ug.autoxpress.model;

/** The person who is logged in. Their role decides which tabs they see. */
public record Employee(int id, String fullName, String role) {

    public boolean is(String... roles) {
        for (String r : roles) {
            if (r.equals(role)) {
                return true;
            }
        }
        return false;
    }
}
