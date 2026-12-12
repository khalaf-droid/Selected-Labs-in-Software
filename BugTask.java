public class BugTask extends Task {

    // private: nobody can write "new BugTask(...)" from outside this class
    private BugTask(String title, String assignee) {
        super(title, assignee);
    }

    // the only way to create a BugTask (called by TaskFactory)
    static BugTask create(String title, String assignee) {
        return new BugTask(title, assignee);
    }

    @Override
    public String getType() {

        return "Bug";
    }

    @Override
    protected void performWork() {
        System.out.println("Reproducing and fixing bug: " + getTitle());
    }

    @Override
    protected void onComplete() {
        System.out.println("Verified bug fix with regression check for: " + getTitle());
    }
}
