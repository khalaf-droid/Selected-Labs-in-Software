public class FeatureTask extends Task {

    // private: nobody can write "new FeatureTask(...)" from outside this class
    private FeatureTask(String title, String assignee) {
        super(title, assignee);
    }

    // the only way to create a FeatureTask (called by TaskFactory)
    static FeatureTask create(String title, String assignee) {
        return new FeatureTask(title, assignee);
    }

    @Override
    public String getType() {
        return "Feature";
    }

    @Override
    protected void performWork() {
        System.out.println("Designing and implementing feature: " + getTitle());
    }
}
