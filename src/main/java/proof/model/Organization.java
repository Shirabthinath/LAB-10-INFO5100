package proof.model;

/** One row of the organizations table (a group inside an enterprise). */
public class Organization {

    private final int id;
    private final String name;

    public Organization(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
